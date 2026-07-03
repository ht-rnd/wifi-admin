package hr.ht.wifi_admin;

import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.MountableFile;

@ExtendWith(SpringExtension.class)
@SpringBootTest(classes = WifiAdminApplication.class)
@AutoConfigureMockMvc
@Testcontainers
public abstract class AbstractIntegrationTest {

    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:latest")
            .withDatabaseName("test")
            .withUsername("test")
            .withPassword("test");

    static final GenericContainer<?> PLATFORM_MOCK = new GenericContainer<>("mockoon/cli:9.2.0")
            .withCopyFileToContainer(MountableFile.forClasspathResource("mockoon/platform-mock.json"), "/data/platform-mock.json")
            .withCommand("--data", "/data/platform-mock.json", "--port", "3000", "--hostname", "0.0.0.0")
            .withExposedPorts(3000);

    static {
        POSTGRES.start();
        PLATFORM_MOCK.start();
    }

    @DynamicPropertySource
    static void registerProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("wifi-platform.soap.endpoint",
                () -> "http://" + PLATFORM_MOCK.getHost() + ":" + PLATFORM_MOCK.getMappedPort(3000) + "/platform");
    }
}