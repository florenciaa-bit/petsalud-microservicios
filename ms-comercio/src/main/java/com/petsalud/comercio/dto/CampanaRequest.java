package com.petsalud.comercio.dto;

import com.petsalud.common.validation.TextoSeguro;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

@Schema(description = "Envio masivo de una promocion, campana de adopcion o evento")
public record CampanaRequest(
        @Schema(description = "Destinatarios (IDs en ms-usuarios)", example = "[3, 4]")
        @NotEmpty @Size(max = 500) List<Long> usuarioIds,
        @Schema(description = "Mensaje", example = "Este sabado: campana de adopcion en sucursal Providencia")
        @NotBlank @TextoSeguro @Size(max = 500) String mensaje,
        @Schema(description = "Tipo", example = "Campana de adopcion")
        @NotBlank @TextoSeguro @Size(max = 50) String tipo) {
}
