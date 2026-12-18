package com.petsalud.common.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.DispatcherType;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import java.io.IOException;
import java.util.Map;

/**
 * Configuracion de seguridad compartida por los tres microservicios: API sin estado,
 * autenticacion con JWT, autorizacion por metodo con @PreAuthorize y cabeceras de proteccion.
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SeguridadComunConfig {

    @Bean
    public JwtUtil jwtUtil(@Value("${jwt.secret}") String secreto,
                           @Value("${jwt.expiration-ms:3600000}") long expiracionMs,
                           @Value("${jwt.issuer:clinica-petsalud}") String emisor) {
        return new JwtUtil(secreto, expiracionMs, emisor);
    }

    /** Swagger UI y el contrato OpenAPI: publicos y de solo lectura. */
    @Bean
    @Order(1)
    public SecurityFilterChain documentacionFilterChain(HttpSecurity http) throws Exception {
        http
                .securityMatcher("/v3/api-docs", "/v3/api-docs/**", "/swagger-ui.html", "/swagger-ui/**")
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .headers(h -> h
                        .contentSecurityPolicy(c -> c.policyDirectives(
                                "default-src 'self'; img-src 'self' data:; style-src 'self' 'unsafe-inline'; frame-ancestors 'none'"))
                        .frameOptions(f -> f.deny()))
                .authorizeHttpRequests(auth -> auth.anyRequest().permitAll());
        return http.build();
    }

    /** Endpoints de negocio: todo exige JWT salvo los POST publicos que declara cada servicio. */
    @Bean
    @Order(2)
    public SecurityFilterChain apiFilterChain(HttpSecurity http, JwtUtil jwtUtil, MonitorSeguridad monitor,
                                              ObjectMapper mapper,
                                              @Value("${seguridad.post-publicos:}") String[] postPublicos) throws Exception {
        JwtAuthenticationFilter filtroJwt = new JwtAuthenticationFilter(jwtUtil, monitor);
        http
                // Sin sesion ni cookies: el token viaja en Authorization, que el navegador no adjunta solo
                .csrf(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .headers(h -> h
                        .contentSecurityPolicy(c -> c.policyDirectives("default-src 'none'; frame-ancestors 'none'"))
                        .frameOptions(f -> f.deny()))
                .authorizeHttpRequests(auth -> {
                    auth.dispatcherTypeMatchers(DispatcherType.ERROR).permitAll();
                    if (postPublicos.length > 0) {
                        auth.requestMatchers(HttpMethod.POST, postPublicos).permitAll();
                    }
                    auth.anyRequest().authenticated();
                })
                .exceptionHandling(e -> e
                        .authenticationEntryPoint((request, response, ex) -> {
                            monitor.noAutenticado(request);
                            escribirError(response, mapper, 401, "Autenticacion requerida");
                        })
                        .accessDeniedHandler((request, response, ex) -> {
                            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
                            monitor.accesoDenegado(auth == null ? null : auth.getName(), request);
                            escribirError(response, mapper, 403, "Acceso denegado");
                        }))
                .addFilterBefore(filtroJwt, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    private void escribirError(HttpServletResponse response, ObjectMapper mapper, int estado, String mensaje)
            throws IOException {
        response.setStatus(estado);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        mapper.writeValue(response.getOutputStream(), Map.of("estado", estado, "error", mensaje));
    }
}
