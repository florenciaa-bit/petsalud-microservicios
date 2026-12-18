package com.petsalud.usuarios.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Token de acceso")
public record LoginResponse(
        @Schema(description = "JWT firmado con HS256", example = "eyJhbGciOiJIUzI1NiJ9...") String token,
        @Schema(description = "Tipo de token", example = "Bearer") String tipo,
        @Schema(description = "Vigencia del token en segundos", example = "3600") long expiraEnSegundos,
        @Schema(description = "Rol del usuario", example = "GERENTE") String rol,
        @Schema(description = "Identificador del usuario", example = "1") Long usuarioId) {
}
