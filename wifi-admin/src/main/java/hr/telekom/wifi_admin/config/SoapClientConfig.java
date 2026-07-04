package hr.telekom.wifi_admin.config;

import hr.telekom.wifi_admin.infrastructure.soap.SanitizingSaajSoapMessageFactory;
import java.util.Map;
import org.glassfish.jaxb.runtime.marshaller.NamespacePrefixMapper;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.oxm.jaxb.Jaxb2Marshaller;
import org.springframework.ws.client.core.WebServiceTemplate;
import org.springframework.ws.transport.http.HttpUrlConnectionMessageSender;

@Configuration
public class SoapClientConfig {

    private static final String PLATFORM_NAMESPACE = "http://wifi-admin.local/platform/v1";
    private static final String SOAP_GENERATED_CONTEXT = "hr.telekom.wifi_admin.infrastructure.soap.generated";

    @Bean
    public Jaxb2Marshaller jaxb2Marshaller() {
        Jaxb2Marshaller marshaller = new Jaxb2Marshaller();
        marshaller.setContextPath(SOAP_GENERATED_CONTEXT);
        marshaller.setMarshallerProperties(Map.of(
                "org.glassfish.jaxb.namespacePrefixMapper",
                platformNamespacePrefixMapper()
        ));
        return marshaller;
    }

    @Bean
    public WebServiceTemplate webServiceTemplate(Jaxb2Marshaller marshaller, WifiPlatformProperties properties) {
        WebServiceTemplate template = new WebServiceTemplate(sanitizingSoapMessageFactory());
        template.setMarshaller(marshaller);
        template.setUnmarshaller(marshaller);
        template.setMessageSender(httpMessageSender(properties));
        return template;
    }

    private NamespacePrefixMapper platformNamespacePrefixMapper() {
        return new NamespacePrefixMapper() {
            @Override
            public String getPreferredPrefix(String namespaceUri, String suggestion, boolean requirePrefix) {
                return PLATFORM_NAMESPACE.equals(namespaceUri) ? "tns" : suggestion;
            }
        };
    }

    private HttpUrlConnectionMessageSender httpMessageSender(WifiPlatformProperties properties) {
        HttpUrlConnectionMessageSender messageSender = new HttpUrlConnectionMessageSender();
        messageSender.setConnectionTimeout(properties.connectTimeout());
        messageSender.setReadTimeout(properties.readTimeout());
        return messageSender;
    }

    private SanitizingSaajSoapMessageFactory sanitizingSoapMessageFactory() {
        SanitizingSaajSoapMessageFactory messageFactory = new SanitizingSaajSoapMessageFactory();
        messageFactory.afterPropertiesSet();
        return messageFactory;
    }
}
