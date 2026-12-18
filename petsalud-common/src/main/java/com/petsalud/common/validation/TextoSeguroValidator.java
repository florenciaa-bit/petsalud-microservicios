package com.petsalud.common.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.util.regex.Pattern;

public class TextoSeguroValidator implements ConstraintValidator<TextoSeguro, String> {

    // Etiquetas HTML y los esquemas o atributos que permiten ejecutar scripts
    private static final Pattern PELIGROSO = Pattern.compile(
            "[<>]|javascript\\s*:|data\\s*:\\s*text/html|\\bon[a-z]+\\s*=",
            Pattern.CASE_INSENSITIVE);

    @Override
    public boolean isValid(String valor, ConstraintValidatorContext contexto) {
        return valor == null || !PELIGROSO.matcher(valor).find();
    }
}
