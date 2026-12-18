package com.petsalud.clinica.hateoas;

import com.petsalud.clinica.controller.CitaController;
import com.petsalud.clinica.controller.ExpedienteMedicoController;
import com.petsalud.clinica.controller.MascotaController;
import com.petsalud.clinica.entity.Cita;
import com.petsalud.common.security.Permisos;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.server.RepresentationModelAssembler;
import org.springframework.stereotype.Component;

import static com.petsalud.common.hateoas.Enlaces.externo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

/** Enlaces de una cita. Las acciones de gestion solo aparecen para el personal. */
@Component
public class CitaModelAssembler implements RepresentationModelAssembler<Cita, EntityModel<Cita>> {

    @Override
    public EntityModel<Cita> toModel(Cita cita) {
        Long mascotaId = cita.getMascota().getId();
        EntityModel<Cita> modelo = EntityModel.of(cita,
                linkTo(methodOn(CitaController.class).obtener(cita.getId())).withSelfRel(),
                linkTo(methodOn(MascotaController.class).obtener(mascotaId)).withRel("mascota"),
                linkTo(methodOn(ExpedienteMedicoController.class).listarPorMascota(mascotaId)).withRel("expedientes"),
                linkTo(methodOn(CitaController.class).listarPorMascota(mascotaId)).withRel("citas-mascota"));

        if (!Cita.CANCELADA.equals(cita.getEstado())) {
            modelo.add(linkTo(methodOn(CitaController.class).cancelar(cita.getId())).withRel("cancelar"));
        }
        if (Permisos.esPersonal()) {
            modelo.add(linkTo(methodOn(CitaController.class).actualizarEstado(cita.getId(), null)).withRel("actualizar-estado"));
            modelo.add(linkTo(methodOn(CitaController.class).listarPorVeterinario(cita.getVeterinarioId())).withRel("agenda-veterinario"));
            modelo.add(externo("veterinario", "/api/usuarios/" + cita.getVeterinarioId()));
            modelo.add(linkTo(methodOn(CitaController.class).listar()).withRel("citas"));
        }
        return modelo;
    }
}
