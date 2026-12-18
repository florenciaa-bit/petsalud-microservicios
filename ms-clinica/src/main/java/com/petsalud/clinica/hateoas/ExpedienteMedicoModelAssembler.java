package com.petsalud.clinica.hateoas;

import com.petsalud.clinica.controller.CitaController;
import com.petsalud.clinica.controller.ExpedienteMedicoController;
import com.petsalud.clinica.controller.MascotaController;
import com.petsalud.clinica.entity.ExpedienteMedico;
import com.petsalud.common.security.Permisos;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.server.RepresentationModelAssembler;
import org.springframework.stereotype.Component;

import static com.petsalud.common.hateoas.Enlaces.externo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

@Component
public class ExpedienteMedicoModelAssembler implements RepresentationModelAssembler<ExpedienteMedico, EntityModel<ExpedienteMedico>> {

    @Override
    public EntityModel<ExpedienteMedico> toModel(ExpedienteMedico registro) {
        Long mascotaId = registro.getMascota().getId();
        EntityModel<ExpedienteMedico> modelo = EntityModel.of(registro,
                linkTo(methodOn(ExpedienteMedicoController.class).obtener(registro.getId())).withSelfRel(),
                linkTo(methodOn(MascotaController.class).obtener(mascotaId)).withRel("mascota"),
                linkTo(methodOn(ExpedienteMedicoController.class).listarPorMascota(mascotaId)).withRel("historial-mascota"),
                linkTo(methodOn(CitaController.class).listarPorMascota(mascotaId)).withRel("citas-mascota"));

        if (Permisos.esPersonal()) {
            modelo.add(linkTo(methodOn(ExpedienteMedicoController.class).listar()).withRel("expedientes"));
            modelo.add(externo("veterinario", "/api/usuarios/" + registro.getVeterinarioId()));
        }
        if (Permisos.esGerente()) {
            modelo.add(linkTo(methodOn(ExpedienteMedicoController.class).eliminar(registro.getId())).withRel("eliminar"));
        }
        return modelo;
    }
}
