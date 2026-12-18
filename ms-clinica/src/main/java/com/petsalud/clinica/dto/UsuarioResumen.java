package com.petsalud.clinica.dto;

/** Respuesta de ms-usuarios con los datos minimos de un usuario. */
public record UsuarioResumen(Long id, String nombre, String apellido, String rol) {
}
