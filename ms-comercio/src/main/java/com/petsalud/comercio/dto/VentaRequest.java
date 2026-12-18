package com.petsalud.comercio.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

@Schema(description = "Productos de la compra. Un ID repetido equivale a otra unidad")
public record VentaRequest(
        @Schema(description = "IDs de productos", example = "[1, 1, 3]")
        @NotEmpty @Size(max = 100) List<@NotNull Long> productosIds) {
}
