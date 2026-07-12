package com.luv2code.ht.wifiadmin.integration;

import org.springframework.boot.test.util.TestPropertyValues;
import org.springframework.context.ApplicationContextInitializer;
import org.springframework.context.ConfigurableApplicationContext;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.lifecycle.Startables;
import org.testcontainers.utility.MountableFile;

class TestcontainersInitializer implements ApplicationContextInitializer<ConfigurableApplicationContext> {

    static PostgreSQLContainer<?> postgres =
            new PostgreSQLContainer<>("postgres:latest")
                    .withReuse(true);

    static GenericContainer<?> platformMock =
            new GenericContainer<>("mockoon/cli:9.2.0")
                    .withExposedPorts(3000)
                    .withCopyFileToContainer(
                            MountableFile.forHostPath("./mockoon/platform-mock.json"),
                            "/data/platform-mock.json"
                    )
                    .withCommand("--data", "/data/platform-mock.json", "--port", "3000", "--hostname", "0.0.0.0")
                    .withReuse(true);

    static {
        Startables.deepStart(postgres, platformMock).join();
    }

    @Override
    public void initialize(ConfigurableApplicationContext ctx) {
        String mockoonUrl = "http://" + platformMock.getHost() + ":" + platformMock.getMappedPort(3000) + "/platform";

        TestPropertyValues.of(
                "spring.datasource.url=" + postgres.getJdbcUrl(),
                "spring.datasource.username=" + postgres.getUsername(),
                "spring.datasource.password=" + postgres.getPassword(),

                "wifi-admin.soap.endpoint=" + mockoonUrl
        ).applyTo(ctx.getEnvironment());
    }
}