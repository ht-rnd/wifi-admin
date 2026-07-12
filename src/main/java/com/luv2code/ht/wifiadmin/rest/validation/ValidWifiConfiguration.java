package com.luv2code.ht.wifiadmin.rest.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = WifiConfigurationDtoValidator.class)
public @interface ValidWifiConfiguration {

    String message() default "Invalid WiFi configuration";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}