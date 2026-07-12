package hr.ht.rnd.wifiadmin.platform;

import java.util.Map;
import org.glassfish.jaxb.runtime.marshaller.NamespacePrefixMapper;
import hr.ht.rnd.wifiadmin.platform.soap.generated.GetCpeIdRequest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.oxm.jaxb.Jaxb2Marshaller;
import org.springframework.ws.client.core.WebServiceTemplate;
import org.springframework.ws.transport.http.HttpUrlConnectionMessageSender;

@Configuration
public class SoapClientConfiguration {
    @Bean
    Jaxb2Marshaller platformMarshaller() {
        var marshaller = new Jaxb2Marshaller();
        marshaller.setPackagesToScan(GetCpeIdRequest.class.getPackageName());
        marshaller.setMarshallerProperties(Map.of(
                "org.glassfish.jaxb.namespacePrefixMapper", new NamespacePrefixMapper() {
                    @Override
                    public String getPreferredPrefix(String namespaceUri, String suggestion, boolean requirePrefix) {
                        return "http://wifi-admin.local/platform/v1".equals(namespaceUri) ? "tns" : suggestion;
                    }
                }));
        return marshaller;
    }

    @Bean
    WebServiceTemplate platformWebServiceTemplate(Jaxb2Marshaller platformMarshaller,
                                                   PlatformProperties properties) {
        var template = new WebServiceTemplate(platformMarshaller);
        var messageFactory = new WhitespaceTolerantSaajSoapMessageFactory();
        messageFactory.afterPropertiesSet();
        template.setMessageFactory(messageFactory);
        template.setDefaultUri(properties.endpoint());
        // The supplied platform mock returns SOAP faults with HTTP 200.
        template.setCheckConnectionForFault(false);
        var sender = new HttpUrlConnectionMessageSender();
        sender.setConnectionTimeout(properties.connectTimeout());
        sender.setReadTimeout(properties.readTimeout());
        template.setMessageSender(sender);
        return template;
    }
}
