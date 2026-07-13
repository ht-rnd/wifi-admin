package hr.telekom.wifi.soap;

import hr.telekom.wifi.domain.EncryptionType;
import hr.telekom.wifi.domain.WifiBand;
import hr.telekom.wifi.domain.WifiConfiguration;
import org.springframework.stereotype.Component;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;

/**
 * Parses SOAP responses from the WiFi platform into the domain model.
 *
 * <p>Parsing is namespace-URI aware (by local name) so it tolerates whichever
 * prefixes the platform happens to use in its responses. A SOAP {@code Fault}
 * is translated into a domain exception: a {@code NotFound} fault code becomes
 * {@link CpeNotFoundException}; anything else becomes
 * {@link PlatformCommunicationException}.
 */
@Component
public class SoapResponseParser {

    public WifiConfiguration parseConfiguration(String responseXml, String cpeIdContext) {
        Document doc = parse(responseXml);

        Element fault = firstByLocalName(doc.getDocumentElement(), "Fault");
        if (fault != null) {
            String faultCode = textOfChild(fault, "faultcode");
            String faultString = textOfChild(fault, "faultstring");
            if (faultCode != null && faultCode.toLowerCase().contains("notfound")) {
                throw new CpeNotFoundException(cpeIdContext, faultString);
            }
            throw new PlatformCommunicationException(
                    "Platform SOAP fault: code=" + faultCode + ", message=" + faultString);
        }

        Element configuration = firstByLocalName(doc.getDocumentElement(), "configuration");
        if (configuration == null) {
            throw new PlatformCommunicationException(
                    "Platform response contained neither a configuration nor a fault");
        }

        try {
            return new WifiConfiguration(
                    textOfChild(configuration, "cpeId"),
                    WifiBand.valueOf(textOfChild(configuration, "wifiBand")),
                    textOfChild(configuration, "ssid"),
                    parseEncryption(textOfChild(configuration, "encryptionType")),
                    emptyToNull(textOfChild(configuration, "password"))
            );
        } catch (IllegalArgumentException | NullPointerException e) {
            throw new PlatformCommunicationException(
                    "Platform returned an unparseable configuration", e);
        }
    }

    private static EncryptionType parseEncryption(String value) {
        return (value == null || value.isEmpty()) ? EncryptionType.OPEN : EncryptionType.valueOf(value);
    }

    private Document parse(String xml) {
        // The mock emits a leading blank line before the XML declaration on some
        // responses, which is illegal XML. Drop anything before the first '<'.
        int start = xml.indexOf('<');
        String sanitized = start > 0 ? xml.substring(start) : xml;
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setNamespaceAware(true);
            // Harden against XXE — we only ever parse trusted-shape SOAP responses.
            factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            factory.setExpandEntityReferences(false);
            return factory.newDocumentBuilder()
                    .parse(new ByteArrayInputStream(sanitized.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new PlatformCommunicationException("Failed to parse platform response as XML", e);
        }
    }

    private static Element firstByLocalName(Element root, String localName) {
        if (localName.equals(root.getLocalName())) {
            return root;
        }
        NodeList children = root.getChildNodes();
        for (int i = 0; i < children.getLength(); i++) {
            Node child = children.item(i);
            if (child.getNodeType() == Node.ELEMENT_NODE) {
                Element found = firstByLocalName((Element) child, localName);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private static String textOfChild(Element parent, String localName) {
        NodeList children = parent.getChildNodes();
        for (int i = 0; i < children.getLength(); i++) {
            Node child = children.item(i);
            if (child.getNodeType() == Node.ELEMENT_NODE && localName.equals(child.getLocalName())) {
                return child.getTextContent().trim();
            }
        }
        return null;
    }

    private static String emptyToNull(String value) {
        return (value == null || value.isEmpty()) ? null : value;
    }
}
