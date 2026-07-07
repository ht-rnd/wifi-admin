package hr.telekom.wifi_admin.security;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

@Component
public class ApiKeyStartupValidator implements ApplicationRunner {

    private final ApiKeyProperties properties;
    private final Environment environment;

    public ApiKeyStartupValidator(ApiKeyProperties properties, Environment environment) {
        this.properties = properties;
        this.environment = environment;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (hasProfile("prod") && hasProfile("secure") && isMissing(properties.apiKey())) {
            throw new IllegalStateException("WIFI_ADMIN_API_KEY must be configured when prod/secure profile is active");
        }
    }

    private boolean hasProfile(String profile) {
        return java.util.Arrays.asList(environment.getActiveProfiles()).contains(profile);
    }

    private boolean isMissing(String apiKey) {
        return apiKey == null || apiKey.isBlank() || "change-me".equals(apiKey);
    }
}
