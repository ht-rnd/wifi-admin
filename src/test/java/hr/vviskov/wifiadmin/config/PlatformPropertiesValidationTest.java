package hr.vviskov.wifiadmin.config;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import java.time.Duration;
import java.util.Set;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PlatformPropertiesValidationTest {

    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void setUp() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void tearDown() {
        factory.close();
    }

    @Test
    void urlBlankFails() {
        PlatformProperties props = new PlatformProperties(
                " ", Duration.ofSeconds(2), Duration.ofSeconds(3), false);

        Set<ConstraintViolation<PlatformProperties>> violations = validator.validate(props);

        assertThat(violations)
                .extracting(cv -> cv.getPropertyPath().toString())
                .contains("url");
    }

    @Test
    void urlNullFails() {
        PlatformProperties props = new PlatformProperties(
                null, Duration.ofSeconds(2), Duration.ofSeconds(3), false);

        Set<ConstraintViolation<PlatformProperties>> violations = validator.validate(props);

        assertThat(violations)
                .extracting(cv -> cv.getPropertyPath().toString())
                .contains("url");
    }

    @Test
    void urlNotAUrlFails() {
        PlatformProperties props = new PlatformProperties(
                "not-a-url", Duration.ofSeconds(2), Duration.ofSeconds(3), false);

        Set<ConstraintViolation<PlatformProperties>> violations = validator.validate(props);

        assertThat(violations)
                .extracting(cv -> cv.getPropertyPath().toString())
                .contains("url");
    }

    @Test
    void connectTimeoutNullFails() {
        PlatformProperties props = new PlatformProperties(
                "http://localhost:8080", null, Duration.ofSeconds(3), false);

        Set<ConstraintViolation<PlatformProperties>> violations = validator.validate(props);

        assertThat(violations)
                .extracting(cv -> cv.getPropertyPath().toString())
                .contains("connectTimeout");
    }

    @Test
    void readTimeoutNullFails() {
        PlatformProperties props = new PlatformProperties(
                "http://localhost:8080", Duration.ofSeconds(2), null, false);

        Set<ConstraintViolation<PlatformProperties>> violations = validator.validate(props);

        assertThat(violations)
                .extracting(cv -> cv.getPropertyPath().toString())
                .contains("readTimeout");
    }

    @Test
    void validPropertiesPassValidation() {
        PlatformProperties props = new PlatformProperties(
                "http://localhost:8080/platform", Duration.ofSeconds(2), Duration.ofSeconds(3), false);

        Set<ConstraintViolation<PlatformProperties>> violations = validator.validate(props);

        assertThat(violations).isEmpty();
    }
}
