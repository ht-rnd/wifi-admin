package com.luv2code.ht.wifiadmin.rest.validation;

import com.luv2code.ht.wifiadmin.entity.EncryptionType;
import com.luv2code.ht.wifiadmin.entity.WifiBand;
import com.luv2code.ht.wifiadmin.rest.dto.WifiConfigurationDTO;
import jakarta.validation.ConstraintValidatorContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class WifiConfigurationDtoValidatorTest {

    private WifiConfigurationDtoValidator validator;

    @Mock
    private ConstraintValidatorContext context;

    @Mock
    private ConstraintValidatorContext.ConstraintViolationBuilder builder;

    @Mock
    private ConstraintValidatorContext.ConstraintViolationBuilder.NodeBuilderCustomizableContext nodeBuilder;

    @BeforeEach
    void setUp() {
        validator = new WifiConfigurationDtoValidator();
    }

    @Test
    void shouldBeValidForOpenNetworkWithoutPassword() {
        WifiConfigurationDTO dto = new WifiConfigurationDTO("CPE_1", WifiBand.BAND_2_4_GHZ, "SSID", EncryptionType.OPEN, null);
        assertThat(validator.isValid(dto, context)).isTrue();
    }

    @Test
    void shouldBeInvalidForOpenNetworkWithPassword() {
        setupContextMock();

        WifiConfigurationDTO dto = new WifiConfigurationDTO("CPE_1", WifiBand.BAND_2_4_GHZ, "SSID", EncryptionType.OPEN, "secret");

        boolean isValid = validator.isValid(dto, context);

        assertThat(isValid).isFalse();
        verify(context).disableDefaultConstraintViolation();
        verify(builder).addPropertyNode("password");
    }

    @Test
    void shouldBeValidForEncryptedNetworkWithPassword() {
        WifiConfigurationDTO dto = new WifiConfigurationDTO("CPE_1", WifiBand.BAND_2_4_GHZ, "SSID", EncryptionType.WPA2_PSK, "password123");
        assertThat(validator.isValid(dto, context)).isTrue();
    }

    @Test
    void shouldBeInvalidForEncryptedNetworkWithoutPassword() {
        setupContextMock();

        WifiConfigurationDTO dto = new WifiConfigurationDTO("CPE_1", WifiBand.BAND_2_4_GHZ, "SSID", EncryptionType.WPA2_PSK, null);

        boolean isValid = validator.isValid(dto, context);

        assertThat(isValid).isFalse();
        verify(context).disableDefaultConstraintViolation();
    }

    private void setupContextMock() {
        when(context.buildConstraintViolationWithTemplate(anyString())).thenReturn(builder);
        when(builder.addPropertyNode(anyString())).thenReturn(nodeBuilder);
    }
}