package hr.ht.wifiadmin.config;

import java.util.Arrays;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.boot.env.OriginTrackedMapPropertySource;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.EnumerablePropertySource;

/**
 * Zaustavi pokretanje s jasnom porukom ako aktivni application-*.yml traži varijablu okoline
 * koja nije postavljena, npr. {@code ${DB_URL}} u prod profilu.
 *
 * <p>Bez ove provjere Spring takvu vrijednost ostavi doslovno ("${DB_URL}") i aplikacija padne
 * kasnije s nejasnom greškom. Vrijednosti sa zadanom vrijednošću ({@code ${LOG_FILE:logs/...}}) se ne provjeravaju.
 * Registrirano u {@code META-INF/spring.factories}.
 */
public class RequiredEnvironmentVariablesCheck implements EnvironmentPostProcessor {

    /** {@code ${IME}} bez zadane vrijednosti. */
    private static final Pattern REQUIRED_VARIABLE = Pattern.compile("\\$\\{([A-Z0-9_]+)}");

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
        Set<String> missing = new TreeSet<>();
        environment.getPropertySources().stream()
                .filter(OriginTrackedMapPropertySource.class::isInstance)   // samo application*.yml/properties
                .map(source -> (EnumerablePropertySource<?>) source)
                .flatMap(source -> Arrays.stream(source.getPropertyNames()).map(source::getProperty))
                .map(String::valueOf)
                .forEach(value -> {
                    Matcher matcher = REQUIRED_VARIABLE.matcher(value);
                    while (matcher.find()) {
                        if (!environment.containsProperty(matcher.group(1))) {
                            missing.add(matcher.group(1));
                        }
                    }
                });

        if (!missing.isEmpty()) {
            throw new IllegalStateException("Nedostaju varijable okoline: " + String.join(", ", missing));
        }
    }
}
