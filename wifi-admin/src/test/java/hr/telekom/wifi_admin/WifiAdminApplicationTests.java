package hr.telekom.wifi_admin;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = "wifi.sync.enabled=false")
class WifiAdminApplicationTests {

	@Test
	void contextLoads() {
	}

}
