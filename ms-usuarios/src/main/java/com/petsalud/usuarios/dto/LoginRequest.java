package com.petsalud.usuarios.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Credenciales de inicio de sesion")
public record LoginRequest(
        @Schema(description = "Correo registrado", example = "gerente@petsalud.cl")
        @NotBlank @Size(max = 254) String email,
        @Schema(description = "Clave del usuario", example = "Gerente2026x")
        @NotBlank @Size(max = 72) String password) {
}
