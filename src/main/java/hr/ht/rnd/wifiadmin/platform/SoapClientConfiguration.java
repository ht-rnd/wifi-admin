package hr.ht.rnd.wifiadmin.platform;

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
        return marshaller;
    }

    @Bean
    WebServiceTemplate platformWebServiceTemplate(Jaxb2Marshaller platformMarshaller,
                                                   PlatformProperties properties) {
        var template = new WebServiceTemplate(platformMarshaller);
        template.setDefaultUri(properties.endpoint());
        var sender = new HttpUrlConnectionMessageSender();
        sender.setConnectionTimeout(properties.connectTimeout());
        sender.setReadTimeout(properties.readTimeout());
        template.setMessageSender(sender);
        return template;
    }
}
