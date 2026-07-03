package hr.ht.wifi_admin.soap;

import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.oxm.jaxb.Jaxb2Marshaller;
import org.springframework.ws.client.core.WebServiceTemplate;
import org.springframework.ws.client.support.interceptor.ClientInterceptor;

@Configuration
public class WifiPlatformSoapConfig {

    @Bean
    public Jaxb2Marshaller wifiPlatformMarshaller() {
        Jaxb2Marshaller marshaller = new Jaxb2Marshaller();
        marshaller.setContextPath("hr.ht.wifi_admin.soap.gen");
        marshaller.setMarshallerProperties(Map.of(
                "org.glassfish.jaxb.namespacePrefixMapper", new WifiPlatformNamespacePrefixMapper()));
        return marshaller;
    }

    @Bean
    public WebServiceTemplate wifiPlatformWebServiceTemplate(
            Jaxb2Marshaller wifiPlatformMarshaller,
            @Value("${wifi-platform.soap.endpoint}") String endpoint) {
        WebServiceTemplate template = new WebServiceTemplate(wifiPlatformMarshaller);
        template.setDefaultUri(endpoint);
        template.setCheckConnectionForFault(false);
        template.setInterceptors(new ClientInterceptor[] { new WifiPlatformSoapEnvelopePrefixInterceptor() });
        return template;
    }
}