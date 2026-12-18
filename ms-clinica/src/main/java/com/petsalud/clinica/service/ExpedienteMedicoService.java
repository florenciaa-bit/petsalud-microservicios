package com.petsalud.clinica.service;

import com.petsalud.common.web.RecursoNoEncontradoException;
import com.petsalud.clinica.cliente.UsuariosClient;
import com.petsalud.clinica.entity.ExpedienteMedico;
import com.petsalud.clinica.repository.ExpedienteMedicoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class ExpedienteMedicoService {

    private final ExpedienteMedicoRepository repositorio;
    private final MascotaService mascotas;
    private final UsuariosClient usuarios;
    private final Clock reloj;

    public ExpedienteMedicoService(ExpedienteMedicoRepository repositorio, MascotaService mascotas,
                                   UsuariosClient usuarios, Clock reloj) {
        this.repositorio = repositorio;
        this.mascotas = mascotas;
        this.usuarios = usuarios;
        this.reloj = reloj;
    }

    @Transactional
    public ExpedienteMedico agregar(Long mascotaId, Long veterinarioId, ExpedienteMedico registro) {
        if (!"EMPLEADO".equals(usuarios.obtenerResumen(veterinarioId).rol())) {
            throw new IllegalArgumentException("El veterinario indicado no tiene rol EMPLEADO");
        }
        registro.setId(null);
        registro.setMascota(mascotas.buscar(mascotaId));
        registro.setVeterinarioId(veterinarioId);
        registro.setFecha(LocalDateTime.now(reloj));
        registro.setRecordatorioEnviado(false);
        return repositorio.save(registro);
    }

    public List<ExpedienteMedico> listar() {
        return repositorio.findAll();
    }

    public Optional<ExpedienteMedico> obtener(Long id) {
        return repositorio.findById(id);
    }

    public List<ExpedienteMedico> listarPorMascota(Long mascotaId) {
        return repositorio.findByMascotaIdOrderByFechaDesc(mascotaId);
    }

    @Transactional
    public void eliminar(Long id) {
        repositorio.delete(repositorio.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Registro no encontrado")));
    }
}
