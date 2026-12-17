package hr.ht.wifiadmin.soap;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.URI;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.stereotype.Component;

/** Komponenta {@code platform} u /actuator/health: prima li SOAP platforma TCP konekcije. */
@Component
public class PlatformHealthIndicator implements HealthIndicator {

    private final String url;
    private final String host;
    private final int port;
    private final int timeoutMs;

    public PlatformHealthIndicator(PlatformProperties properties) {
        URI uri = URI.create(properties.url());
        this.url = properties.url();
        this.host = uri.getHost();
        this.port = portOf(uri);
        this.timeoutMs = (int) properties.connectTimeout().toMillis();
    }

    @Override
    public Health health() {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), timeoutMs);
            return Health.up().withDetail("url", url).build();
        } catch (IOException e) {
            return Health.down().withDetail("url", url).withDetail("error", e.toString()).build();
        }
    }

    private static int portOf(URI uri) {
        if (uri.getPort() != -1) {
            return uri.getPort();
        }
        return "https".equals(uri.getScheme()) ? 443 : 80;
    }
}
