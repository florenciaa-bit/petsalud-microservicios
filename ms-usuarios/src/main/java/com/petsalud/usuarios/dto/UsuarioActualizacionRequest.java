package com.petsalud.usuarios.dto;

import com.petsalud.common.validation.TextoSeguro;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Datos editables del perfil")
public record UsuarioActualizacionRequest(
        @Schema(description = "Nombre", example = "Ana")
        @NotBlank @TextoSeguro @Size(max = 100) String nombre,
        @Schema(description = "Apellido", example = "Perez")
        @NotBlank @TextoSeguro @Size(max = 100) String apellido,
        @Schema(description = "Telefono", example = "+56912345678")
        @TextoSeguro @Size(max = 20) String telefono,
        @Schema(description = "Direccion", example = "Av. Providencia 1234, Santiago")
        @TextoSeguro @Size(max = 200) String direccion) {
}
