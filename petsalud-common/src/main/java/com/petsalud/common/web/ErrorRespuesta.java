package com.petsalud.common.web;

import io.swagger.v3.oas.annotations.media.Schema;

/** Formato de los errores de la API. */
@Schema(description = "Respuesta de error")
public record ErrorRespuesta(
        @Schema(description = "Codigo HTTP", example = "403") int estado,
        @Schema(description = "Mensaje generico, sin detalles internos", example = "Acceso denegado") String error) {
}
