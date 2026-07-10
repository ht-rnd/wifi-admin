package com.ht.wifiadmin.integration;

import com.ht.wifiadmin.model.dto.EncryptionType;
import com.ht.wifiadmin.model.dto.LoginResponse;
import com.ht.wifiadmin.model.dto.WifiBand;
import com.ht.wifiadmin.model.dto.WifiConfigurationDto;
import com.ht.wifiadmin.model.dto.WifiConfigurationSummaryDto;
import com.ht.wifiadmin.service.IWifiService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.data.domain.PageImpl;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.client.RestClient;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * End-to-end security test: the legacy {@code /wifi-parameter} endpoints stay open (200 with no auth), while
 * the new {@code /2.0} endpoints enforce JWT + RBAC (VIEWER = GET only, ADMIN = GET + PUT, unauthenticated =
 * 401). Runs the real security filter chain and native API versioning against a Postgres (Testcontainers) so
 * the demo users are seeded; {@link IWifiService} is mocked so the tests don't touch the SOAP platform.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
class WifiSecurityIT {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:17-alpine");

    private static final WifiConfigurationDto SAMPLE =
            new WifiConfigurationDto("CPE_001", WifiBand.BAND_2_4_GHZ, "Office", EncryptionType.WPA2_PSK, "seed-pass-01");
    private static final WifiConfigurationSummaryDto SAMPLE_SUMMARY =
            new WifiConfigurationSummaryDto("CPE_001", WifiBand.BAND_2_4_GHZ, "Office", EncryptionType.WPA2_PSK, java.time.Instant.parse("2026-01-01T00:00:00Z"));
    private static final String PUT_BODY = """
            {"cpeId":"CPE_001","wifiBand":"BAND_5_GHZ","ssid":"Office-5G","encryptionType":"WPA2_PSK","password":"new-pass-123"}""";

    @Value("${local.server.port}")
    int port;

    @MockitoBean
    IWifiService wifiService; // avoid real SOAP calls — this test is about security, not the platform

    @BeforeEach
    void stubService() {
        when(wifiService.getWifiParameter(any())).thenReturn(SAMPLE);
        when(wifiService.updateWifiParameter(any())).thenReturn(SAMPLE);
        when(wifiService.listWifiParameters(any())).thenReturn(new PageImpl<>(List.of(SAMPLE_SUMMARY)));
    }

    // --- legacy endpoints: fully open, never touched by the security filter chain -----------------

    @Test
    void legacyGetIsOpenWithoutAuth() {
        assertThat(get("/wifi-parameter/CPE_001", null).getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void legacyPutIsOpenWithoutAuth() {
        assertThat(put("/wifi-parameter", PUT_BODY, null).getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    // --- /2.0 endpoints: unauthenticated is rejected ---------------------------------------------

    @Test
    void v2GetWithoutTokenIsUnauthorized() {
        assertThat(get("/2.0/wifi-parameter/CPE_001", null).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void v2PutWithoutTokenIsUnauthorized() {
        assertThat(put("/2.0/wifi-parameter", PUT_BODY, null).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    // --- VIEWER: read-only on /2.0 ---------------------------------------------------------------

    @Test
    void viewerCanGetButIsForbiddenToPutV2() {
        String token = login("viewer", "viewer123");
        assertThat(get("/2.0/wifi-parameter/CPE_001", token).getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(put("/2.0/wifi-parameter", PUT_BODY, token).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    // --- ADMIN: full access on /2.0 --------------------------------------------------------------

    @Test
    void adminCanGetAndPutV2() {
        String token = login("admin", "admin123");
        assertThat(get("/2.0/wifi-parameter/CPE_001", token).getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(put("/2.0/wifi-parameter", PUT_BODY, token).getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    // --- list endpoint (GET /2.0/wifi-parameter) — used by the frontend table/cards ---------------

    @Test
    void listRequiresAuthentication() {
        assertThat(get("/2.0/wifi-parameter", null).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void viewerAndAdminCanListV2() {
        assertThat(get("/2.0/wifi-parameter", login("viewer", "viewer123")).getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(get("/2.0/wifi-parameter", login("admin", "admin123")).getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void listIsPaginatedSummaryWithLastSyncedAtAndNoPassword() {
        ResponseEntity<String> response = get("/2.0/wifi-parameter?page=0&size=20", login("viewer", "viewer123"));
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody())
                .contains("\"content\"")            // paginated wrapper
                .contains("\"totalElements\"")
                .contains("\"cpeId\":\"CPE_001\"")
                .contains("\"lastSyncedAt\"")
                .doesNotContain("password");
    }

    // --- CORS: the browser frontend origin is allowed --------------------------------------------

    @Test
    void corsAllowsConfiguredFrontendOrigin() {
        ResponseEntity<String> response = RestClient.create().get()
                .uri(url("/2.0/wifi-parameter"))
                .headers(headers -> {
                    headers.setBearerAuth(login("viewer", "viewer123"));
                    headers.set("Origin", "http://localhost:8082");
                })
                .retrieve()
                .onStatus(HttpStatusCode::isError, (req, res) -> { /* keep the status, don't throw */ })
                .toEntity(String.class);

        assertThat(response.getHeaders().getAccessControlAllowOrigin()).isEqualTo("http://localhost:8082");
    }

    // --- helpers ---------------------------------------------------------------------------------

    private String login(String username, String password) {
        LoginResponse response = RestClient.create().post()
                .uri(url("/auth/login"))
                .contentType(MediaType.APPLICATION_JSON)
                .body("{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}")
                .retrieve()
                .body(LoginResponse.class);
        return response.token();
    }

    private ResponseEntity<String> get(String path, String token) {
        return RestClient.create().get()
                .uri(url(path))
                .headers(headers -> { if (token != null) headers.setBearerAuth(token); })
                .retrieve()
                .onStatus(HttpStatusCode::isError, (req, res) -> { /* keep the status, don't throw */ })
                .toEntity(String.class);
    }

    private ResponseEntity<String> put(String path, String json, String token) {
        return RestClient.create().put()
                .uri(url(path))
                .contentType(MediaType.APPLICATION_JSON)
                .headers(headers -> { if (token != null) headers.setBearerAuth(token); })
                .body(json)
                .retrieve()
                .onStatus(HttpStatusCode::isError, (req, res) -> { /* keep the status, don't throw */ })
                .toEntity(String.class);
    }

    private String url(String path) {
        return "http://localhost:" + port + path;
    }
}
