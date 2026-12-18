package com.petsalud.usuarios.dto;

import com.petsalud.common.validation.TextoSeguro;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Schema(description = "Datos de registro. El rol siempre es CLIENTE.")
public record RegistroRequest(
        @Schema(description = "Correo del cliente", example = "cliente@mail.cl")
        @NotBlank @Email @Size(max = 254) String email,
        @Schema(description = "Minimo 8 caracteres, con letras y numeros", example = "Clave2026x")
        @NotBlank @Size(min = 8, max = 72)
        @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).+$", message = "Debe contener letras y numeros")
        String password,
        @Schema(description = "Nombre", example = "Ana")
        @NotBlank @TextoSeguro @Size(max = 100) String nombre,
        @Schema(description = "Apellido", example = "Perez")
        @NotBlank @TextoSeguro @Size(max = 100) String apellido,
        @Schema(description = "Telefono", example = "+56912345678")
        @TextoSeguro @Size(max = 20) String telefono,
        @Schema(description = "Direccion", example = "Av. Providencia 1234, Santiago")
        @TextoSeguro @Size(max = 200) String direccion) {
}
