package com.petsalud.common.security;

import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Registra eventos de seguridad y alerta ante intentos repetidos de inicio de sesion. */
@Component
public class MonitorSeguridad {

    private static final Logger log = LoggerFactory.getLogger("SEGURIDAD");
    private static final int UMBRAL_FALLOS = 5;
    private static final Duration VENTANA = Duration.ofMinutes(15);
    private static final int MAX_IPS = 10_000;

    private record Fallos(int cantidad, Instant inicio) {
    }

    private final Map<String, Fallos> fallosPorIp = new ConcurrentHashMap<>();

    public void loginExitoso(String email, HttpServletRequest request) {
        fallosPorIp.remove(request.getRemoteAddr());
        log.info("LOGIN_OK usuario={} ip={}", limpiar(email), request.getRemoteAddr());
    }

    public void loginFallido(String email, HttpServletRequest request) {
        String ip = request.getRemoteAddr();
        log.warn("LOGIN_FALLIDO usuario={} ip={}", limpiar(email), ip);
        if (fallosPorIp.size() >= MAX_IPS) {
            fallosPorIp.clear();
        }
        Instant ahora = Instant.now();
        Fallos actual = fallosPorIp.merge(ip, new Fallos(1, ahora), (previo, nuevo) ->
                previo.inicio().plus(VENTANA).isBefore(ahora) ? nuevo : new Fallos(previo.cantidad() + 1, previo.inicio()));
        if (actual.cantidad() >= UMBRAL_FALLOS) {
            log.error("ALERTA_FUERZA_BRUTA ip={} fallos={}", ip, actual.cantidad());
        }
    }

    public void tokenInvalido(HttpServletRequest request, String motivo) {
        log.warn("TOKEN_INVALIDO motivo={} ip={} ruta={}", motivo, request.getRemoteAddr(), limpiar(request.getRequestURI()));
    }

    public void noAutenticado(HttpServletRequest request) {
        log.warn("NO_AUTENTICADO metodo={} ruta={} ip={}", request.getMethod(), limpiar(request.getRequestURI()), request.getRemoteAddr());
    }

    public void accesoDenegado(String usuario, HttpServletRequest request) {
        log.warn("ACCESO_DENEGADO usuario={} metodo={} ruta={} ip={}",
                limpiar(usuario), request.getMethod(), limpiar(request.getRequestURI()), request.getRemoteAddr());
    }

    public void entradaRechazada(HttpServletRequest request) {
        log.warn("ENTRADA_RECHAZADA ruta={} ip={}", limpiar(request.getRequestURI()), request.getRemoteAddr());
    }

    // Evita que un valor con saltos de linea falsifique entradas en el registro
    private String limpiar(String valor) {
        return valor == null ? "-" : valor.replaceAll("[\\r\\n\\t]", "_");
    }
}
