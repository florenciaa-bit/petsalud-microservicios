package com.petsalud.clinica.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Resultado de una ejecucion de recordatorios")
public record ResultadoRecordatorios(
        @Schema(description = "Recordatorios de citas enviados", example = "2") int citas,
        @Schema(description = "Recordatorios de controles, vacunas o desparasitaciones enviados", example = "1") int controles,
        @Schema(description = "Envios fallidos, se reintentan en la proxima ejecucion", example = "0") int fallidos) {
}
