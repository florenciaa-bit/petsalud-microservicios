package com.petsalud.common.security;

import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtUtilTest {

    private static final String CLAVE = "VmFsb3JEZVBydWViYVNvbG9QYXJhTGFzUHJ1ZWJhc0F1dG9tYXRpY2FzMTIzNDU=";
    private static final String OTRA = "T3RyYUNsYXZlRGVQcnVlYmFRdWVOb0VzTGFEZWxTZXJ2aWRvcjEyMzQ1Njc4OTA=";

    private final JwtUtil jwt = new JwtUtil(CLAVE, 60_000, "clinica-petsalud");

    @Test
    @DisplayName("JWT-U1 el token conserva id, correo y rol")
    void generaYValida() {
        UsuarioAutenticado u = jwt.validarToken(jwt.generarToken(7L, "ana@mail.cl", "CLIENTE"));
        assertThat(u).isEqualTo(new UsuarioAutenticado(7L, "ana@mail.cl", "CLIENTE"));
        assertThat(u.getName()).isEqualTo("ana@mail.cl");
    }

    @Test
    @DisplayName("JWT-U2 token de servicio con rol SERVICIO")
    void tokenServicio() {
        UsuarioAutenticado u = jwt.validarToken(jwt.generarTokenServicio("ms-clinica"));
        assertThat(u.rol()).isEqualTo(JwtUtil.ROL_SERVICIO);
        assertThat(u.email()).isEqualTo("ms-clinica");
    }

    @Test
    @DisplayName("JWT-U3 rechaza token alterado")
    void alterado() {
        String t = jwt.generarToken(1L, "a@mail.cl", "CLIENTE");
        String alterado = t.substring(0, t.length() - 3) + (t.endsWith("AAA") ? "BBB" : "AAA");
        assertThatThrownBy(() -> jwt.validarToken(alterado)).isInstanceOf(JwtException.class);
    }

    @Test
    @DisplayName("JWT-U4 rechaza token firmado con otra clave")
    void otraClave() {
        String t = new JwtUtil(OTRA, 60_000, "clinica-petsalud").generarToken(1L, "a@mail.cl", "GERENTE");
        assertThatThrownBy(() -> jwt.validarToken(t)).isInstanceOf(JwtException.class);
    }

    @Test
    @DisplayName("JWT-U5 rechaza token expirado")
    void expirado() {
        String t = new JwtUtil(CLAVE, -1_000, "clinica-petsalud").generarToken(1L, "a@mail.cl", "CLIENTE");
        assertThatThrownBy(() -> jwt.validarToken(t)).isInstanceOf(JwtException.class);
    }

    @Test
    @DisplayName("JWT-U6 rechaza token de otro emisor")
    void otroEmisor() {
        String t = new JwtUtil(CLAVE, 60_000, "otro-sistema").generarToken(1L, "a@mail.cl", "CLIENTE");
        assertThatThrownBy(() -> jwt.validarToken(t)).isInstanceOf(JwtException.class);
    }

    @Test
    @DisplayName("JWT-U7 rechaza claves de menos de 256 bits")
    void claveCorta() {
        assertThatThrownBy(() -> new JwtUtil("Y29ydGE=", 60_000, "x")).isInstanceOf(RuntimeException.class);
    }
}
