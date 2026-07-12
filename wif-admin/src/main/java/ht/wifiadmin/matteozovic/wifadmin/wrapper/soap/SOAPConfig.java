package ht.wifiadmin.matteozovic.wifadmin.wrapper.soap;

import ht.wifiadmin.matteozovic.wifadmin.wrapper.client.SOAPClient;

import ht.wifiadmin.matteozovic.wifadmin.config.SoapProperties;
import org.glassfish.jaxb.runtime.marshaller.NamespacePrefixMapper;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.oxm.jaxb.Jaxb2Marshaller;
import org.springframework.ws.client.support.interceptor.ClientInterceptor;

import org.springframework.ws.soap.saaj.SaajSoapMessageFactory;
import org.springframework.ws.transport.http.HttpUrlConnectionMessageSender;


import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;


@Configuration
public class SOAPConfig {




    @Bean
    public SOAPClient wifiPlatformClient(SoapProperties soapProperties,
                                         Jaxb2Marshaller marshaller,
                                         WiFiSoapMapper wiFiSoapMapper,
                                         SaajSoapMessageFactory messageFactory,
                                         HttpUrlConnectionMessageSender messageSender,
                                         SoapFaultInterceptor soapFaultInterceptor,
                                         SoapLoggingInterceptor soapLoggingInterceptor
                                        ){
        SOAPClient client=new SOAPClient(soapProperties.action().getCpe(), soapProperties.action().updateCpe(), wiFiSoapMapper);
        client.setDefaultUri(soapProperties.defaultUri());
        client.setMarshaller(marshaller);
        client.setUnmarshaller(marshaller);
        client.setMessageFactory(messageFactory);
        client.setMessageSender(messageSender);
        List<ClientInterceptor> interceptors=new ArrayList<>();
        interceptors.add(soapFaultInterceptor);
        interceptors.add(soapLoggingInterceptor);
        client.setInterceptors(interceptors.toArray(new ClientInterceptor[0]));
        return client;
    }

    @Bean
    public SoapFaultInterceptor soapFaultInterceptor(){
        return new SoapFaultInterceptor();
    }
    @Bean
    public SoapLoggingInterceptor soapLoggingInterceptor(){
        return new SoapLoggingInterceptor();
    }
    @Bean
    public Jaxb2Marshaller marshaller(){
        Jaxb2Marshaller marshaller=new Jaxb2Marshaller();
        marshaller.setContextPath("local.wifi_admin.platform.v1");
        Map<String,Object> properties =new HashMap<>();
        properties.put("org.glassfish.jaxb.namespacePrefixMapper",
                new NamespacePrefixMapper() {
                    @Override
                    public String getPreferredPrefix(
                            String namespaceUri,
                            String suggestion,
                            boolean requirePrefix
                    ) {
                        if ("http://wifi-admin.local/platform/v1".equals(namespaceUri)) {
                            return "tns";
                        }
                      return suggestion;
                    }
                });
        marshaller.setMarshallerProperties(properties);
        return marshaller;
    }

    @Bean
    public SaajSoapMessageFactory messageFactory() {
        SanitizeSoap factory =new SanitizeSoap();
        factory.afterPropertiesSet();
        return factory;
    }

    @Bean
    public HttpUrlConnectionMessageSender messageSender(){
        HttpUrlConnectionMessageSender sender=new HttpUrlConnectionMessageSender();
        sender.setConnectionTimeout(Duration.ofSeconds(3));
        sender.setReadTimeout(Duration.ofSeconds(30));
        return  sender;
    }

}
