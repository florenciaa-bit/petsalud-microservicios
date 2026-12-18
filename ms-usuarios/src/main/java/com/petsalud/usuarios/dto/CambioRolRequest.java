package com.petsalud.usuarios.dto;

import com.petsalud.usuarios.entity.Rol;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

@Schema(description = "Cambio de rol")
public record CambioRolRequest(
        @Schema(description = "Nuevo rol", example = "EMPLEADO") @NotNull Rol rol) {
}
