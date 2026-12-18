package com.petsalud.usuarios.dto;

import com.petsalud.usuarios.entity.Rol;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Datos minimos de un usuario para otros microservicios")
public record UsuarioResumen(
        @Schema(description = "Identificador", example = "2") Long id,
        @Schema(description = "Nombre", example = "Empleado") String nombre,
        @Schema(description = "Apellido", example = "PetSalud") String apellido,
        @Schema(description = "Rol", example = "EMPLEADO") Rol rol) {
}
