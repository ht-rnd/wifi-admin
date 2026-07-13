package hr.telekom.wifi.soap;

import hr.telekom.wifi.domain.WifiConfiguration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * SOAP client for the legacy WiFi platform. Wraps the two WSDL operations
 * ({@code getCpeID}, {@code updateCpeId}) behind a plain domain-oriented API.
 *
 * <p>The platform returns HTTP 200 even for {@code NotFound} faults, so the
 * response body is always parsed regardless of status code. Transport-level
 * failures (timeout, connection refused, 5xx) are surfaced as
 * {@link PlatformCommunicationException}.
 */
@Component
public class WifiPlatformClient {

    private static final Logger log = LoggerFactory.getLogger(WifiPlatformClient.class);
    private static final MediaType TEXT_XML_UTF8 = MediaType.parseMediaType("text/xml; charset=utf-8");

    private final RestClient restClient;
    private final SoapEnvelopeBuilder envelopeBuilder;
    private final SoapResponseParser responseParser;

    public WifiPlatformClient(RestClient platformRestClient,
                              SoapEnvelopeBuilder envelopeBuilder,
                              SoapResponseParser responseParser) {
        this.restClient = platformRestClient;
        this.envelopeBuilder = envelopeBuilder;
        this.responseParser = responseParser;
    }

    public WifiConfiguration getConfiguration(String cpeId) {
        String request = envelopeBuilder.getCpeIdRequest(cpeId);
        String response = call(SoapEnvelopeBuilder.SOAPACTION_GET, request, cpeId);
        return responseParser.parseConfiguration(response, cpeId);
    }

    public WifiConfiguration updateConfiguration(WifiConfiguration configuration) {
        String request = envelopeBuilder.updateCpeIdRequest(configuration);
        String response = call(SoapEnvelopeBuilder.SOAPACTION_UPDATE, request, configuration.cpeId());
        return responseParser.parseConfiguration(response, configuration.cpeId());
    }

    private String call(String soapAction, String requestBody, String cpeIdContext) {
        log.debug("Calling platform SOAPAction={} for cpeId={}", soapAction, cpeIdContext);
        try {
            // Use exchange() to read the raw response stream directly, bypassing HTTP
            // message converters and content negotiation entirely. The platform encodes
            // NotFound as an HTTP-200 SOAP fault and unknown SOAPActions as HTTP 500,
            // and its Content-Type is unreliable; reading bytes for every status and
            // letting the parser classify the body is the most robust approach.
            String body = restClient.post()
                    .contentType(TEXT_XML_UTF8)
                    .header("SOAPAction", "\"" + soapAction + "\"")
                    .body(requestBody)
                    .exchange((request, response) -> {
                        try {
                            byte[] bytes = response.getBody().readAllBytes();
                            return new String(bytes, StandardCharsets.UTF_8);
                        } catch (IOException ex) {
                            throw new PlatformCommunicationException("Failed to read platform response", ex);
                        }
                    }, false);
            if (body == null || body.isBlank()) {
                throw new PlatformCommunicationException("Empty response from platform");
            }
            return body;
        } catch (RestClientException e) {
            throw new PlatformCommunicationException(
                    "Failed to communicate with the WiFi platform: " + e.getMessage(), e);
        }
    }
}
