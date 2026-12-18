package com.petsalud.gateway;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cloud.gateway.route.Route;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/** Verifica que cada ruta publica llegue al microservicio correcto. */
@SpringBootTest(properties = "logging.file.name=")
class GatewayRutasTest {

    @Autowired
    private RouteLocator rutas;

    private String destino(String path) {
        MockServerWebExchange exchange = MockServerWebExchange.from(MockServerHttpRequest.get(path));
        List<Route> lista = rutas.getRoutes().collectList().block();
        return lista.stream()
                .filter(r -> Boolean.TRUE.equals(Mono.from(r.getPredicate().apply(exchange)).block()))
                .map(Route::getId)
                .findFirst().orElse("sin-ruta");
    }

    @Test
    @DisplayName("GW-01 existen las 3 rutas de API y las 3 de documentacion")
    void rutasDefinidas() {
        assertThat(rutas.getRoutes().map(Route::getId).collectList().block())
                .containsExactlyInAnyOrder("ms-usuarios", "ms-clinica", "ms-comercio",
                        "docs-usuarios", "docs-clinica", "docs-comercio");
    }

    @Test
    @DisplayName("GW-02 cada ruta publica se enruta al microservicio que corresponde")
    void enrutamiento() {
        Map<String, String> esperado = Map.of(
                "/api/auth/login", "ms-usuarios",
                "/api/usuarios/3", "ms-usuarios",
                "/api/mascotas/1", "ms-clinica",
                "/api/citas", "ms-clinica",
                "/api/expedientes/mascota/1", "ms-clinica",
                "/api/productos", "ms-comercio",
                "/api/ventas/usuario/3", "ms-comercio",
                "/api/reportes/tendencias", "ms-comercio",
                "/docs/clinica/v3/api-docs", "docs-clinica",
                "/api/desconocido", "sin-ruta");
        esperado.forEach((ruta, id) -> assertThat(destino(ruta)).as(ruta).isEqualTo(id));
    }
}
