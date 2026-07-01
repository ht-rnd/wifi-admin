package com.example.wifiadmin.client;

import com.example.wifiadmin.exception.CpeNotFoundException;
import com.example.wifiadmin.exception.PlatformCommunicationException;
import com.example.wifiadmin.generated.EncryptionType;
import com.example.wifiadmin.generated.WifiBandType;
import com.example.wifiadmin.generated.WifiConfigurationType;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;

import javax.xml.parsers.DocumentBuilderFactory;
import java.io.StringReader;

@Component
@Slf4j
public class WifiPlatformSoapClient {

    private final RestTemplate restTemplate = new RestTemplate();

    @Value("${platform.url}")
    private String platformUrl;

    public WifiConfigurationType getCpeConfiguration(String cpeId) {
        try {
            String soapBody = buildGetCpeRequest(cpeId);
            String responseBody = sendSoapRequest(soapBody, "http://wifi-admin.local/platform/v1#getCpeID");
            return parseConfiguration(responseBody);
        } catch (CpeNotFoundException | PlatformCommunicationException e) {
            throw e;
        } catch (Exception e) {
            log.error("Greška pri komunikaciji s SOAP platformom za CPE ID {}", cpeId, e);
            throw new PlatformCommunicationException("Greška pri komunikaciji s SOAP platformom: " + e.getMessage(), e);
        }
    }

    public WifiConfigurationType updateCpeConfiguration(WifiConfigurationType configuration) {
        try {
            String soapBody = buildUpdateCpeRequest(configuration);
            String responseBody = sendSoapRequest(soapBody, "http://wifi-admin.local/platform/v1#updateCpeId");
            return parseConfiguration(responseBody);
        } catch (CpeNotFoundException | PlatformCommunicationException e) {
            throw e;
        } catch (Exception e) {
            log.error("Greška pri komunikaciji s SOAP platformom za CPE ID {}", configuration.getCpeId(), e);
            throw new PlatformCommunicationException("Greška pri komunikaciji s SOAP platformom: " + e.getMessage(), e);
        }
    }

    private String sendSoapRequest(String soapBody, String soapAction) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.TEXT_XML);
        headers.set("SOAPAction", soapAction);

        HttpEntity<String> requestEntity = new HttpEntity<>(soapBody, headers);
        ResponseEntity<String> responseEntity = restTemplate.postForEntity(platformUrl, requestEntity, String.class);

        if (!responseEntity.getStatusCode().is2xxSuccessful()) {
            throw new PlatformCommunicationException("SOAP platform vratio status: " + responseEntity.getStatusCode());
        }

        return responseEntity.getBody();
    }

    private String buildGetCpeRequest(String cpeId) {
        return "<?xml version=\"1.0\" encoding=\"UTF-8\"?>"
                + "<soapenv:Envelope xmlns:soapenv=\"http://schemas.xmlsoap.org/soap/envelope/\" "
                + "xmlns:v1=\"http://wifi-admin.local/platform/v1\">"
                + "<soapenv:Body><v1:GetCpeIdRequest><v1:cpeId>" + escapeXml(cpeId) + "</v1:cpeId></v1:GetCpeIdRequest></soapenv:Body>"
                + "</soapenv:Envelope>";
    }

    private String buildUpdateCpeRequest(WifiConfigurationType configuration) {
        String encryptionType = configuration.getEncryptionType() != null
                ? configuration.getEncryptionType().value()
                : "OPEN";
        String password = configuration.getPassword() == null ? "" : configuration.getPassword();

        return "<?xml version=\"1.0\" encoding=\"UTF-8\"?>"
                + "<soapenv:Envelope xmlns:soapenv=\"http://schemas.xmlsoap.org/soap/envelope/\" "
                + "xmlns:v1=\"http://wifi-admin.local/platform/v1\">"
                + "<soapenv:Body><v1:UpdateCpeIdRequest><v1:configuration>"
                + "<v1:cpeId>" + escapeXml(configuration.getCpeId()) + "</v1:cpeId>"
                + "<v1:wifiBand>" + escapeXml(configuration.getWifiBand().value()) + "</v1:wifiBand>"
                + "<v1:ssid>" + escapeXml(configuration.getSsid()) + "</v1:ssid>"
                + "<v1:encryptionType>" + escapeXml(encryptionType) + "</v1:encryptionType>"
                + "<v1:password>" + escapeXml(password) + "</v1:password>"
                + "</v1:configuration></v1:UpdateCpeIdRequest></soapenv:Body>"
                + "</soapenv:Envelope>";
    }

    private WifiConfigurationType parseConfiguration(String responseBody) throws Exception {
        String normalizedBody = responseBody != null ? responseBody.replaceFirst("^\\s*<\\?xml[^>]*>\\s*", "") : "";

        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);
        Document document = factory.newDocumentBuilder().parse(new InputSource(new StringReader(normalizedBody)));

        NodeList faultNodes = document.getElementsByTagNameNS("*", "Fault");
        if (faultNodes.getLength() > 0) {
            String faultString = getChildText((Element) faultNodes.item(0), "faultstring");
            throw new PlatformCommunicationException("SOAP greška: " + faultString);
        }

        NodeList configurationNodes = document.getElementsByTagNameNS("*", "configuration");
        if (configurationNodes.getLength() == 0) {
            throw new PlatformCommunicationException("Prazan odgovor od platforme");
        }

        Element configurationElement = (Element) configurationNodes.item(0);
        WifiConfigurationType configuration = new WifiConfigurationType();
        configuration.setCpeId(getChildText(configurationElement, "cpeId"));
        configuration.setSsid(getChildText(configurationElement, "ssid"));
        configuration.setPassword(getChildText(configurationElement, "password"));

        String wifiBandValue = getChildText(configurationElement, "wifiBand");
        if (wifiBandValue != null && !wifiBandValue.isBlank()) {
            configuration.setWifiBand(WifiBandType.fromValue(wifiBandValue));
        }

        String encryptionValue = getChildText(configurationElement, "encryptionType");
        if (encryptionValue != null && !encryptionValue.isBlank()) {
            configuration.setEncryptionType(EncryptionType.fromValue(encryptionValue));
        }

        return configuration;
    }

    private String getChildText(Element parent, String childName) {
        NodeList nodes = parent.getElementsByTagNameNS("*", childName);
        if (nodes.getLength() == 0) {
            return null;
        }
        return nodes.item(0).getTextContent();
    }

    private String escapeXml(String value) {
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
