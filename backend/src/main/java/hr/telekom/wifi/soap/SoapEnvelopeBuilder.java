package hr.telekom.wifi.soap;

import hr.telekom.wifi.domain.WifiConfiguration;
import org.springframework.stereotype.Component;

/**
 * Builds SOAP 1.1 request envelopes for the WiFi platform.
 *
 * <p>The prefixes are deliberately fixed to {@code soap:} (envelope) and
 * {@code tns:} (platform namespace) to match the Mockoon mock, which extracts
 * request fields by literal prefix path rather than by namespace URI. A
 * generic JAXB/SAAJ client would emit arbitrary prefixes and the mock would
 * fail to read the request.
 */
@Component
public class SoapEnvelopeBuilder {

    public static final String PLATFORM_NAMESPACE = "http://wifi-admin.local/platform/v1";
    public static final String SOAPACTION_GET = PLATFORM_NAMESPACE + "#getCpeID";
    public static final String SOAPACTION_UPDATE = PLATFORM_NAMESPACE + "#updateCpeId";

    private static final String ENVELOPE_OPEN = """
            <?xml version="1.0" encoding="UTF-8"?>
            <soap:Envelope xmlns:soap="http://schemas.xmlsoap.org/soap/envelope/" \
            xmlns:tns="http://wifi-admin.local/platform/v1">
              <soap:Body>
            """;
    private static final String ENVELOPE_CLOSE = """
              </soap:Body>
            </soap:Envelope>
            """;

    public String getCpeIdRequest(String cpeId) {
        return ENVELOPE_OPEN
                + "    <tns:GetCpeIdRequest>\n"
                + "      <tns:cpeId>" + escape(cpeId) + "</tns:cpeId>\n"
                + "    </tns:GetCpeIdRequest>\n"
                + ENVELOPE_CLOSE;
    }

    public String updateCpeIdRequest(WifiConfiguration config) {
        StringBuilder body = new StringBuilder(ENVELOPE_OPEN);
        body.append("    <tns:UpdateCpeIdRequest>\n");
        body.append("      <tns:configuration>\n");
        body.append("        <tns:cpeId>").append(escape(config.cpeId())).append("</tns:cpeId>\n");
        body.append("        <tns:wifiBand>").append(config.wifiBand().name()).append("</tns:wifiBand>\n");
        body.append("        <tns:ssid>").append(escape(config.ssid())).append("</tns:ssid>\n");
        body.append("        <tns:encryptionType>").append(config.encryptionType().name()).append("</tns:encryptionType>\n");
        if (config.password() != null && !config.password().isEmpty()) {
            body.append("        <tns:password>").append(escape(config.password())).append("</tns:password>\n");
        }
        body.append("      </tns:configuration>\n");
        body.append("    </tns:UpdateCpeIdRequest>\n");
        body.append(ENVELOPE_CLOSE);
        return body.toString();
    }

    private static String escape(String value) {
        if (value == null) {
            return "";
        }
        return value
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&apos;");
    }
}
