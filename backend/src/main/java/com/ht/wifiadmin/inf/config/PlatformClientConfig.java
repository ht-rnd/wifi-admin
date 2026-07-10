package com.ht.wifiadmin.inf.config;

import com.ht.wifiadmin.platform.generated.WifiPlatformPortType;
import com.ht.wifiadmin.soap.LenientSoapResponseInterceptor;
import com.ht.wifiadmin.soap.PlatformNamespaces;
import org.apache.cxf.endpoint.Client;
import org.apache.cxf.frontend.ClientProxy;
import org.apache.cxf.jaxb.JAXBDataBinding;
import org.apache.cxf.jaxws.JaxWsProxyFactoryBean;
import org.apache.cxf.transport.http.HTTPConduit;
import org.apache.cxf.transports.http.configuration.ConnectionType;
import org.apache.cxf.transports.http.configuration.HTTPClientPolicy;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Map;

/**
 * Builds the JAX-WS client for the WiFi platform. The port interface + JAXB beans are generated from
 * {@code wsdl/wifi-platform.wsdl} by the CXF {@code wsdl2java} plugin (see pom.xml).
 *
 * <p><strong>Prefix note:</strong> the Mockoon mock matches literal, prefixed XML paths and accepts either
 * {@code soap:}/{@code tns:} or {@code soapenv:}/{@code v1:}. CXF already emits {@code soap:} for the SOAP 1.1
 * envelope; we pin the platform namespace to {@code tns} via the JAXB namespace map so the payload lands on
 * the {@code soap:}/{@code tns:} branch. Two further mock quirks (a stray newline before {@code <?xml?>} and an
 * undeclared {@code tns:} prefix in faults) are smoothed over by {@link LenientSoapResponseInterceptor}.</p>
 */
@Configuration
@EnableConfigurationProperties(SoapProperties.class)
public class PlatformClientConfig {

    @Bean
    WifiPlatformPortType wifiPlatformPort(SoapProperties properties) {
        // CXF 4's default java.net.http conduit resets the connection against the Mockoon/Node mock;
        // force the classic URLConnection conduit, which the mock handles cleanly.
        System.setProperty("org.apache.cxf.transport.http.forceURLConnection", "true");

        JAXBDataBinding dataBinding = new JAXBDataBinding();
        dataBinding.setNamespaceMap(Map.of(PlatformNamespaces.PLATFORM_NS, "tns"));

        JaxWsProxyFactoryBean factory = new JaxWsProxyFactoryBean();
        factory.setServiceClass(WifiPlatformPortType.class);
        factory.setAddress(properties.endpoint());
        factory.setDataBinding(dataBinding);

        WifiPlatformPortType port = (WifiPlatformPortType) factory.create();
        configureClient(port, properties);
        return port;
    }

    private void configureClient(WifiPlatformPortType port, SoapProperties properties) {
        Client client = ClientProxy.getClient(port);

        // Tolerate the mock's slightly-malformed responses (leading whitespace, undeclared tns: in faults).
        client.getInInterceptors().add(new LenientSoapResponseInterceptor());
        client.getInFaultInterceptors().add(new LenientSoapResponseInterceptor());

        HTTPConduit conduit = (HTTPConduit) client.getConduit();
        HTTPClientPolicy policy = new HTTPClientPolicy();
        policy.setConnectionTimeout(properties.connectTimeout().toMillis());
        policy.setReceiveTimeout(properties.readTimeout().toMillis());
        // The Node mock resets on CXF's chunked + Expect:100-continue handshake; send a plain buffered body.
        policy.setAllowChunking(false);
        policy.setConnection(ConnectionType.CLOSE);
        conduit.setClient(policy);
    }
}
