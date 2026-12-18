package com.petsalud.common.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Rechaza texto con etiquetas HTML o scripts, para prevenir XSS almacenado. */
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = TextoSeguroValidator.class)
public @interface TextoSeguro {
    String message() default "El texto contiene caracteres no permitidos";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}
