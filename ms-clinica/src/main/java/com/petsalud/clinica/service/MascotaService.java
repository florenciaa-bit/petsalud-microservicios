package com.petsalud.clinica.service;

import com.petsalud.common.web.RecursoNoEncontradoException;
import com.petsalud.clinica.cliente.UsuariosClient;
import com.petsalud.clinica.dto.UsuarioResumen;
import com.petsalud.clinica.entity.Mascota;
import com.petsalud.clinica.repository.MascotaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class MascotaService {

    private final MascotaRepository repositorio;
    private final UsuariosClient usuarios;

    public MascotaService(MascotaRepository repositorio, UsuariosClient usuarios) {
        this.repositorio = repositorio;
        this.usuarios = usuarios;
    }

    /** Registra la mascota despues de confirmar en ms-usuarios que el propietario es un cliente. */
    @Transactional
    public Mascota registrar(Mascota mascota, Long propietarioId) {
        UsuarioResumen propietario = usuarios.obtenerResumen(propietarioId);
        if (!"CLIENTE".equals(propietario.rol())) {
            throw new IllegalArgumentException("El propietario debe ser un cliente");
        }
        mascota.setId(null);
        mascota.setPropietarioId(propietarioId);
        return repositorio.save(mascota);
    }

    public Optional<Mascota> obtener(Long id) {
        return repositorio.findById(id);
    }

    public Mascota buscar(Long id) {
        return repositorio.findById(id).orElseThrow(() -> new RecursoNoEncontradoException("Mascota no encontrada"));
    }

    @Transactional
    public Mascota actualizar(Long id, Mascota datos) {
        Mascota mascota = buscar(id);
        mascota.setNombre(datos.getNombre());
        mascota.setEspecie(datos.getEspecie());
        mascota.setRaza(datos.getRaza());
        mascota.setFechaNacimiento(datos.getFechaNacimiento());
        mascota.setSexo(datos.getSexo());
        return repositorio.save(mascota);
    }

    @Transactional
    public void eliminar(Long id) {
        repositorio.delete(buscar(id));
    }

    public List<Mascota> listarPorPropietario(Long propietarioId) {
        return repositorio.findByPropietarioId(propietarioId);
    }
}
