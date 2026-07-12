package com.luv2code.ht.wifiadmin.rest.validation;

import com.luv2code.ht.wifiadmin.entity.EncryptionType;
import com.luv2code.ht.wifiadmin.rest.dto.WifiConfigurationDTO;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import org.springframework.util.StringUtils;

public class WifiConfigurationDtoValidator
        implements ConstraintValidator<ValidWifiConfiguration, WifiConfigurationDTO> {

    @Override
    public boolean isValid(
            WifiConfigurationDTO dto,
            ConstraintValidatorContext context
    ) {

        if (dto == null) {
            return true;
        }

        EncryptionType encryptionType =
                dto.encryptionType() == null
                        ? EncryptionType.OPEN
                        : dto.encryptionType();

        if (encryptionType == EncryptionType.OPEN) {
            if (StringUtils.hasText(dto.password())) {
                context.disableDefaultConstraintViolation();
                context.buildConstraintViolationWithTemplate(
                                "Password must not be provided for OPEN WiFi networks")
                        .addPropertyNode("password")
                        .addConstraintViolation();
                return false;
            }
        } else {
            if (!StringUtils.hasText(dto.password())) {
                context.disableDefaultConstraintViolation();
                context.buildConstraintViolationWithTemplate(
                                "Password is required for encrypted WiFi networks")
                        .addPropertyNode("password")
                        .addConstraintViolation();
                return false;
            }
        }

        return true;
    }
}