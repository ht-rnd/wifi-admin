package hr.ht.wifiadmin.soap;

import java.util.Map;
import org.glassfish.jaxb.runtime.marshaller.NamespacePrefixMapper;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.oxm.jaxb.Jaxb2Marshaller;
import org.springframework.ws.client.core.WebServiceTemplate;
import org.springframework.ws.transport.http.HttpUrlConnectionMessageSender;

@Configuration
public class SoapConfig {

    @Bean
    public Jaxb2Marshaller platformMarshaller() {
        Jaxb2Marshaller marshaller = new Jaxb2Marshaller();
        // klase generirane iz wsdl/wifi-platform.wsdl (jaxb-maven-plugin u pom.xml)
        marshaller.setPackagesToScan("hr.ht.wifiadmin.soap.generated");
        // Elementi platforme dobivaju prefiks tns: (umjesto JAXB-ovog ns2:) jer ga mock traži.
        marshaller.setMarshallerProperties(Map.of(
                "org.glassfish.jaxb.namespacePrefixMapper", new PlatformPrefixMapper()));
        return marshaller;
    }

    @Bean
    public PlatformSoapMessageFactory platformMessageFactory() {
        return new PlatformSoapMessageFactory(); // SOAP 1.1 (default)
    }

    @Bean
    public WebServiceTemplate platformWebServiceTemplate(Jaxb2Marshaller platformMarshaller,
                                                         PlatformSoapMessageFactory platformMessageFactory,
                                                         PlatformProperties properties) {
        HttpUrlConnectionMessageSender sender = new HttpUrlConnectionMessageSender();
        sender.setConnectionTimeout(properties.connectTimeout());
        sender.setReadTimeout(properties.readTimeout());

        WebServiceTemplate template = new WebServiceTemplate(platformMessageFactory);
        template.setMarshaller(platformMarshaller);
        template.setUnmarshaller(platformMarshaller);
        template.setDefaultUri(properties.url());
        template.setMessageSender(sender);
        // Platforma vraća SOAP Fault i sa HTTP statusom 200 (npr. "CPE not found").
        // Bez ovoga Spring WS traži fault samo kod HTTP 500 i fault bi promaknuo.
        template.setCheckConnectionForFault(false);
        return template;
    }

    /** Kaže JAXB-u koji prefiks koristiti za namespace platforme. */
    static class PlatformPrefixMapper extends NamespacePrefixMapper {
        @Override
        public String getPreferredPrefix(String namespaceUri, String suggestion, boolean requirePrefix) {
            return WifiPlatformClient.PLATFORM_NS.equals(namespaceUri)
                    ? WifiPlatformClient.PLATFORM_PREFIX
                    : suggestion;
        }
    }
}
