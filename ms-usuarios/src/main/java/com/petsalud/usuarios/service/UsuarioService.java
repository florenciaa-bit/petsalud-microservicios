package com.petsalud.usuarios.service;

import com.petsalud.usuarios.dto.RegistroRequest;
import com.petsalud.usuarios.dto.UsuarioActualizacionRequest;
import com.petsalud.usuarios.entity.Rol;
import com.petsalud.usuarios.entity.Usuario;

import java.util.List;
import java.util.Optional;

public interface UsuarioService {

    Usuario registrar(RegistroRequest datos);

    /** Devuelve el usuario si el correo existe y la clave coincide con el hash BCrypt. */
    Optional<Usuario> autenticar(String email, String password);

    Optional<Usuario> obtener(Long id);

    Usuario actualizar(Long id, UsuarioActualizacionRequest datos);

    Usuario cambiarRol(Long id, Rol rol);

    void eliminar(Long id);

    List<Usuario> listar();
}
