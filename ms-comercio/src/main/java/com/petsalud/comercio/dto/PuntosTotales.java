package com.petsalud.comercio.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Saldo de puntos de un cliente")
public record PuntosTotales(
        @Schema(description = "ID del cliente", example = "3") Long usuarioId,
        @Schema(description = "Puntos acumulados", example = "135") int puntos) {
}
