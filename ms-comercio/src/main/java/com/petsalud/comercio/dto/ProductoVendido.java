package com.petsalud.comercio.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.hateoas.server.core.Relation;

import java.math.BigDecimal;

@Relation(itemRelation = "producto", collectionRelation = "productos")
@Schema(description = "Producto con su demanda acumulada")
public record ProductoVendido(
        @Schema(description = "ID del producto", example = "1") Long productoId,
        @Schema(description = "Nombre", example = "Royal Canin Adulto 3 kg") String nombre,
        @Schema(description = "Categoria", example = "Alimentos") String categoria,
        @Schema(description = "Unidades vendidas", example = "12") Long unidades,
        @Schema(description = "Ingresos en pesos", example = "191880") BigDecimal ingresos) {
}
