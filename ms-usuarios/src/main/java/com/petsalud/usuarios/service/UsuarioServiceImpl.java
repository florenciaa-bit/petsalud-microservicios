package com.petsalud.usuarios.service;

import com.petsalud.common.web.RecursoNoEncontradoException;
import com.petsalud.usuarios.dto.RegistroRequest;
import com.petsalud.usuarios.dto.UsuarioActualizacionRequest;
import com.petsalud.usuarios.entity.Rol;
import com.petsalud.usuarios.entity.Usuario;
import com.petsalud.usuarios.repository.UsuarioRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class UsuarioServiceImpl implements UsuarioService {

    private final UsuarioRepository repositorio;
    private final PasswordEncoder encoder;

    public UsuarioServiceImpl(UsuarioRepository repositorio, PasswordEncoder encoder) {
        this.repositorio = repositorio;
        this.encoder = encoder;
    }

    @Override
    @Transactional
    public Usuario registrar(RegistroRequest datos) {
        if (repositorio.findByEmail(datos.email()).isPresent()) {
            throw new IllegalArgumentException("El email ya esta registrado");
        }
        // El rol no viene del cliente: todo registro publico crea un CLIENTE
        return repositorio.save(Usuario.builder()
                .email(datos.email())
                .password(encoder.encode(datos.password()))
                .nombre(datos.nombre())
                .apellido(datos.apellido())
                .telefono(datos.telefono())
                .direccion(datos.direccion())
                .rol(Rol.CLIENTE)
                .build());
    }

    @Override
    public Optional<Usuario> autenticar(String email, String password) {
        return repositorio.findByEmail(email).filter(u -> encoder.matches(password, u.getPassword()));
    }

    @Override
    public Optional<Usuario> obtener(Long id) {
        return repositorio.findById(id);
    }

    @Override
    @Transactional
    public Usuario actualizar(Long id, UsuarioActualizacionRequest datos) {
        Usuario usuario = buscar(id);
        usuario.setNombre(datos.nombre());
        usuario.setApellido(datos.apellido());
        usuario.setTelefono(datos.telefono());
        usuario.setDireccion(datos.direccion());
        return repositorio.save(usuario);
    }

    @Override
    @Transactional
    public Usuario cambiarRol(Long id, Rol rol) {
        Usuario usuario = buscar(id);
        usuario.setRol(rol);
        return repositorio.save(usuario);
    }

    @Override
    @Transactional
    public void eliminar(Long id) {
        repositorio.delete(buscar(id));
    }

    @Override
    public List<Usuario> listar() {
        return repositorio.findAll();
    }

    private Usuario buscar(Long id) {
        return repositorio.findById(id).orElseThrow(() -> new RecursoNoEncontradoException("Usuario no encontrado"));
    }
}
