package com.petsalud.comercio.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.hateoas.server.core.Relation;

import java.math.BigDecimal;

@Relation(itemRelation = "categoria", collectionRelation = "categorias")
@Schema(description = "Tendencia de compra por categoria")
public record VentasCategoria(
        @Schema(description = "Categoria", example = "Alimentos") String categoria,
        @Schema(description = "Unidades vendidas", example = "30") Long unidades,
        @Schema(description = "Ingresos en pesos", example = "450000") BigDecimal ingresos) {
}
