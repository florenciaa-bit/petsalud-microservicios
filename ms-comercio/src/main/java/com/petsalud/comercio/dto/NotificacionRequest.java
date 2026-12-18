package com.petsalud.comercio.dto;

import com.petsalud.common.validation.TextoSeguro;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Mensaje para un usuario")
public record NotificacionRequest(
        @Schema(description = "Contenido", example = "Recuerde su cita del 20 de diciembre")
        @NotBlank @TextoSeguro @Size(max = 500) String mensaje,
        @Schema(description = "Tipo de notificacion", example = "Recordatorio")
        @NotBlank @TextoSeguro @Size(max = 50) String tipo) {
}
