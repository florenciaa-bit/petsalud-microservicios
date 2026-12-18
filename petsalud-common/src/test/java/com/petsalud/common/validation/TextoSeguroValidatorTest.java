package com.petsalud.common.validation;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class TextoSeguroValidatorTest {

    private final TextoSeguroValidator validador = new TextoSeguroValidator();

    @ParameterizedTest
    @DisplayName("XSS-U1 rechaza contenido que podria ejecutar scripts")
    @ValueSource(strings = {"<script>alert(1)</script>", "<img src=x onerror=alert(1)>", "javascript:alert(1)",
            "JaVaScRiPt :alert(1)", "texto onload=hack()", "data:text/html,hola"})
    void rechaza(String valor) {
        assertThat(validador.isValid(valor, null)).isFalse();
    }

    @ParameterizedTest
    @DisplayName("XSS-U2 acepta texto normal, con tildes y simbolos comunes")
    @ValueSource(strings = {"Control anual", "Vacuna antirrábica 2026", "Ñandú & compañía", "Precio: $15.990", "Onda corta"})
    void acepta(String valor) {
        assertThat(validador.isValid(valor, null)).isTrue();
    }
}
