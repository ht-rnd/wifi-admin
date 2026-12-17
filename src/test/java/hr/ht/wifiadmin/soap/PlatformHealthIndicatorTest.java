package hr.ht.wifiadmin.soap;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.ServerSocket;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.springframework.boot.actuate.health.Status;

class PlatformHealthIndicatorTest {

    private static PlatformHealthIndicator indicatorFor(int port) {
        return new PlatformHealthIndicator(new PlatformProperties(
                "http://localhost:" + port + "/platform", Duration.ofMillis(500), Duration.ofSeconds(1)));
    }

    @Test
    void upWhenPlatformAcceptsConnections() throws Exception {
        try (ServerSocket platform = new ServerSocket(0)) {
            assertThat(indicatorFor(platform.getLocalPort()).health().getStatus()).isEqualTo(Status.UP);
        }
    }

    @Test
    void downWhenNothingListens() throws Exception {
        int freePort;
        try (ServerSocket probe = new ServerSocket(0)) {
            freePort = probe.getLocalPort();
        }

        assertThat(indicatorFor(freePort).health().getStatus()).isEqualTo(Status.DOWN);
    }
}
