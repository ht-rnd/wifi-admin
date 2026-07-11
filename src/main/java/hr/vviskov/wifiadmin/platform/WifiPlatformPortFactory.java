package hr.vviskov.wifiadmin.platform;

import hr.vviskov.wifiadmin.config.PlatformProperties;
import hr.vviskov.wifiadmin.platform.generated.WifiPlatformPortType;
import java.util.Set;
import org.apache.cxf.ext.logging.LoggingFeature;
import org.apache.cxf.frontend.ClientProxy;
import org.apache.cxf.jaxws.JaxWsProxyFactoryBean;
import org.apache.cxf.transport.http.HTTPConduit;
import org.apache.cxf.transports.http.configuration.HTTPClientPolicy;

public final class WifiPlatformPortFactory {

    private static final Set<String> SENSITIVE_ELEMENTS = Set.of("password");

    private WifiPlatformPortFactory() {}

    public static WifiPlatformPortType create(PlatformProperties props) {
        JaxWsProxyFactoryBean factory = new JaxWsProxyFactoryBean();
        factory.setServiceClass(WifiPlatformPortType.class);
        factory.setAddress(props.url());
        if (props.logEnvelopes()) {
            LoggingFeature logging = new LoggingFeature();
            logging.setSensitiveElementNames(SENSITIVE_ELEMENTS);
            factory.getFeatures().add(logging);
        }
        WifiPlatformPortType port = (WifiPlatformPortType) factory.create();

        HTTPConduit conduit = (HTTPConduit) ClientProxy.getClient(port).getConduit();
        HTTPClientPolicy policy = new HTTPClientPolicy();
        policy.setConnectionTimeout(props.connectTimeout().toMillis());
        policy.setReceiveTimeout(props.readTimeout().toMillis());
        policy.setVersion("1.1");
        conduit.setClient(policy);
        ClientProxy.getClient(port).getInInterceptors().add(new StripXmlDeclarationInterceptor());
        return port;
    }
}
