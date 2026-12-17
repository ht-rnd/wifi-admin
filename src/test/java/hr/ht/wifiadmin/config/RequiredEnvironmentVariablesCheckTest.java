package hr.ht.wifiadmin.config;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.boot.env.OriginTrackedMapPropertySource;
import org.springframework.core.env.MapPropertySource;
import org.springframework.mock.env.MockEnvironment;

class RequiredEnvironmentVariablesCheckTest {

    private final RequiredEnvironmentVariablesCheck check = new RequiredEnvironmentVariablesCheck();

    private static MockEnvironment environmentWithConfigFile(Map<String, Object> yaml) {
        MockEnvironment environment = new MockEnvironment();
        environment.getPropertySources().addLast(new OriginTrackedMapPropertySource("application-prod.yml", yaml));
        return environment;
    }

    @Test
    void listsAllMissingVariables() {
        MockEnvironment environment = environmentWithConfigFile(Map.of(
                "spring.datasource.url", "${DB_URL}",
                "wifi.password-encryption-key", "${WIFI_PASSWORD_KEY}"));

        assertThatThrownBy(() -> check.postProcessEnvironment(environment, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Nedostaju varijable okoline: DB_URL, WIFI_PASSWORD_KEY");
    }

    @Test
    void passesWhenVariablesAreSet() {
        MockEnvironment environment = environmentWithConfigFile(Map.of("spring.datasource.url", "${DB_URL}"));
        environment.getPropertySources().addFirst(new MapPropertySource("env", Map.of("DB_URL", "jdbc:x")));

        assertThatCode(() -> check.postProcessEnvironment(environment, null)).doesNotThrowAnyException();
    }

    @Test
    void ignoresVariablesWithDefaultValue() {
        MockEnvironment environment = environmentWithConfigFile(Map.of("logging.file.name", "${LOG_FILE:logs/app.log}"));

        assertThatCode(() -> check.postProcessEnvironment(environment, null)).doesNotThrowAnyException();
    }
}
