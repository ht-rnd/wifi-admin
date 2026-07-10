package com.ht.wifiadmin.integration;

import com.github.tomakehurst.wiremock.WireMockServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.web.client.RestClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import com.ht.wifiadmin.repository.WifiConfigRepository;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.containing;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.options;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * End-to-end integration test of the REST → generated CXF SOAP client path, with the platform stubbed by
 * WireMock (in-JVM) and a real Postgres via Testcontainers. The stubbed responses deliberately reproduce the
 * real Mockoon mock's quirks — a leading newline before {@code <?xml?>} and an undeclared {@code tns:} prefix
 * in the fault — so this test also proves {@code LenientSoapResponseInterceptor} works (it would fail without
 * it), and it exercises the DB cache-aside path end-to-end.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
class WifiPlatformIT {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:17-alpine");

    private static final WireMockServer WIRE_MOCK = new WireMockServer(options().dynamicPort());

    @Value("${local.server.port}")
    int port;

    @Autowired
    WifiConfigRepository repository;

    @BeforeAll
    static void startWireMock() {
        WIRE_MOCK.start();
    }

    @AfterAll
    static void stopWireMock() {
        WIRE_MOCK.stop();
    }

    @DynamicPropertySource
    static void platformEndpoint(DynamicPropertyRegistry registry) {
        registry.add("platform.soap.endpoint", () -> WIRE_MOCK.baseUrl() + "/platform");
    }

    @BeforeEach
    void resetStubs() {
        WIRE_MOCK.resetAll();
        repository.deleteAll(); // start each test with an empty cache

        // getCpeID (existing CPE) — note the leading '\n' before <?xml?> that a strict parser rejects.
        WIRE_MOCK.stubFor(post(urlEqualTo("/platform"))
                .withHeader("SOAPAction", containing("getCpeID"))
                .withRequestBody(containing("CPE_001"))
                .willReturn(soap(GET_RESPONSE)));

        // getCpeID (missing CPE) — fault whose <faultcode>tns:NotFound</faultcode> uses an undeclared tns prefix.
        WIRE_MOCK.stubFor(post(urlEqualTo("/platform"))
                .withHeader("SOAPAction", containing("getCpeID"))
                .withRequestBody(containing("CPE_999"))
                .willReturn(soap(NOT_FOUND_FAULT)));

        // updateCpeId — echoes the applied config, again with the leading-newline quirk.
        WIRE_MOCK.stubFor(post(urlEqualTo("/platform"))
                .withHeader("SOAPAction", containing("updateCpeId"))
                .willReturn(soap(UPDATE_RESPONSE)));
    }

    @Test
    void getReturnsConfigurationFromPlatform() {
        ResponseEntity<String> response = get("/wifi-parameter/CPE_001");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody())
                .contains("\"cpeId\":\"CPE_001\"")
                .contains("\"wifiBand\":\"BAND_2_4_GHZ\"")
                .contains("\"encryptionType\":\"WPA2_PSK\"");
    }

    @Test
    void unknownCpeIsMappedTo404() {
        ResponseEntity<String> response = get("/wifi-parameter/CPE_999");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody()).contains("\"code\":\"CPE_NOT_FOUND\"");
    }

    @Test
    void putUpdatesConfiguration() {
        ResponseEntity<String> response = put("/wifi-parameter", """
                {"cpeId":"CPE_001","wifiBand":"BAND_5_GHZ","ssid":"Office-5G","encryptionType":"WPA2_PSK","password":"new-pass"}""");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody())
                .contains("\"ssid\":\"Office-5G\"")
                .contains("\"wifiBand\":\"BAND_5_GHZ\"");
    }

    @Test
    void openApiSpecIsServed() {
        ResponseEntity<String> response = get("/openapi.yaml");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody())
                .contains("/wifi-parameter/{cpeId}")
                .contains("/wifi-parameter:")
                .contains("/auth/login:")
                .contains("/2.0/wifi-parameter:")
                .contains("/2.0/wifi-parameter/{cpeId}:")
                .contains("Legacy WiFi (open)")
                .contains("WiFi 2.0 (JWT)")
                .contains("bearerAuth:")
                .contains("security:")
                .contains("operationId: listWifiParametersV2")
                .contains("operationId: getWifiParameterV2")
                .contains("operationId: putWifiParameterV2");
    }

    @Test
    void secondReadIsServedFromCacheWithoutHittingThePlatform() {
        get("/wifi-parameter/CPE_001"); // miss → platform → stored
        get("/wifi-parameter/CPE_001"); // fresh → served from the database

        WIRE_MOCK.verify(1, postRequestedFor(urlEqualTo("/platform"))
                .withHeader("SOAPAction", containing("getCpeID")));
    }

    // --- helpers -------------------------------------------------------------------------------------

    private ResponseEntity<String> get(String path) {
        return RestClient.create().get()
                .uri("http://localhost:" + port + path)
                .retrieve()
                .onStatus(HttpStatusCode::isError, (req, res) -> { /* keep the status, don't throw */ })
                .toEntity(String.class);
    }

    private ResponseEntity<String> put(String path, String json) {
        return RestClient.create().put()
                .uri("http://localhost:" + port + path)
                .contentType(MediaType.APPLICATION_JSON)
                .body(json)
                .retrieve()
                .onStatus(HttpStatusCode::isError, (req, res) -> { /* keep the status, don't throw */ })
                .toEntity(String.class);
    }

    private static com.github.tomakehurst.wiremock.client.ResponseDefinitionBuilder soap(String body) {
        return aResponse()
                .withStatus(200)
                .withHeader("Content-Type", "text/xml; charset=utf-8")
                .withBody(body);
    }

    // Leading "\n" is intentional: reproduces the mock's stray newline before the XML declaration.
    private static final String GET_RESPONSE = "\n" + """
            <?xml version="1.0" encoding="UTF-8"?>
            <soap:Envelope xmlns:soap="http://schemas.xmlsoap.org/soap/envelope/" xmlns:tns="http://wifi-admin.local/platform/v1">
              <soap:Body>
                <tns:GetCpeIdResponse>
                  <tns:configuration>
                    <tns:cpeId>CPE_001</tns:cpeId>
                    <tns:wifiBand>BAND_2_4_GHZ</tns:wifiBand>
                    <tns:ssid>Office-2G</tns:ssid>
                    <tns:encryptionType>WPA2_PSK</tns:encryptionType>
                    <tns:password>seed-01</tns:password>
                  </tns:configuration>
                </tns:GetCpeIdResponse>
              </soap:Body>
            </soap:Envelope>""";

    // No xmlns:tns declared — the faultcode QName prefix is intentionally undeclared, like the real mock.
    private static final String NOT_FOUND_FAULT = """
            <?xml version="1.0" encoding="UTF-8"?>
            <soap:Envelope xmlns:soap="http://schemas.xmlsoap.org/soap/envelope/">
              <soap:Body>
                <soap:Fault>
                  <faultcode>tns:NotFound</faultcode>
                  <faultstring>CPE not found</faultstring>
                </soap:Fault>
              </soap:Body>
            </soap:Envelope>""";

    private static final String UPDATE_RESPONSE = "\n" + """
            <?xml version="1.0" encoding="UTF-8"?>
            <soap:Envelope xmlns:soap="http://schemas.xmlsoap.org/soap/envelope/" xmlns:tns="http://wifi-admin.local/platform/v1">
              <soap:Body>
                <tns:UpdateCpeIdResponse>
                  <tns:configuration>
                    <tns:cpeId>CPE_001</tns:cpeId>
                    <tns:wifiBand>BAND_5_GHZ</tns:wifiBand>
                    <tns:ssid>Office-5G</tns:ssid>
                    <tns:encryptionType>WPA2_PSK</tns:encryptionType>
                    <tns:password>new-pass</tns:password>
                  </tns:configuration>
                </tns:UpdateCpeIdResponse>
              </soap:Body>
            </soap:Envelope>""";
}
