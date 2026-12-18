package com.petsalud.gateway.filter;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.cloud.gateway.route.Route;
import org.springframework.cloud.gateway.support.ServerWebExchangeUtils;
import org.springframework.core.Ordered;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * Registra cada peticion que pasa por el gateway: metodo, ruta, microservicio destino,
 * codigo de respuesta y tiempo. No registra cabeceras para no dejar tokens en los logs.
 */
@Component
public class RegistroPeticionesFilter implements GlobalFilter, Ordered {

    private static final Logger log = LoggerFactory.getLogger(RegistroPeticionesFilter.class);

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        long inicio = System.currentTimeMillis();
        return chain.filter(exchange).doFinally(senal -> {
            Route ruta = exchange.getAttribute(ServerWebExchangeUtils.GATEWAY_ROUTE_ATTR);
            HttpStatusCode estado = exchange.getResponse().getStatusCode();
            log.info("{} {} -> {} [{}] {} ms",
                    exchange.getRequest().getMethod(),
                    exchange.getRequest().getURI().getRawPath(),
                    ruta != null ? ruta.getId() : "sin-ruta",
                    estado != null ? estado.value() : "-",
                    System.currentTimeMillis() - inicio);
        });
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE;
    }
}
