package hr.ht.wifiadmin.soap;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.springframework.ws.soap.saaj.SaajSoapMessage;

class PlatformSoapMessageFactoryTest {

    @Test
    void parsesResponseWithBlankLineBeforeXmlDeclaration() throws Exception {
        // ovako mock odgovara na updateCpeId: prazan red prije <?xml ...?>
        String response = """

                <?xml version="1.0" encoding="UTF-8"?>
                <soap:Envelope xmlns:soap="http://schemas.xmlsoap.org/soap/envelope/">
                  <soap:Body><ok xmlns="urn:test"/></soap:Body>
                </soap:Envelope>""";

        PlatformSoapMessageFactory factory = new PlatformSoapMessageFactory();
        factory.afterPropertiesSet();

        SaajSoapMessage message = factory.createWebServiceMessage(
                new ByteArrayInputStream(response.getBytes(StandardCharsets.UTF_8)));

        assertThat(message.getSoapBody().getPayloadSource()).isNotNull();
        assertThat(message.hasFault()).isFalse();
    }
}
