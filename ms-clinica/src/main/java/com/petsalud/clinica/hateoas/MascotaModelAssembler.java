package com.petsalud.clinica.hateoas;

import com.petsalud.clinica.controller.CitaController;
import com.petsalud.clinica.controller.ExpedienteMedicoController;
import com.petsalud.clinica.controller.MascotaController;
import com.petsalud.clinica.entity.Mascota;
import com.petsalud.common.security.Permisos;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.server.RepresentationModelAssembler;
import org.springframework.stereotype.Component;

import static com.petsalud.common.hateoas.Enlaces.externo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

@Component
public class MascotaModelAssembler implements RepresentationModelAssembler<Mascota, EntityModel<Mascota>> {

    @Override
    public EntityModel<Mascota> toModel(Mascota mascota) {
        Long id = mascota.getId();
        EntityModel<Mascota> modelo = EntityModel.of(mascota,
                linkTo(methodOn(MascotaController.class).obtener(id)).withSelfRel(),
                linkTo(methodOn(CitaController.class).listarPorMascota(id)).withRel("citas"),
                linkTo(methodOn(ExpedienteMedicoController.class).listarPorMascota(id)).withRel("expedientes"),
                linkTo(methodOn(CitaController.class).agendar(id, null, null, null)).withRel("agendar-cita"),
                linkTo(methodOn(MascotaController.class).actualizar(id, null)).withRel("actualizar"));

        Long propietarioId = mascota.getPropietarioId();
        modelo.add(externo("propietario", "/api/usuarios/" + propietarioId));
        modelo.add(linkTo(methodOn(MascotaController.class).listarPorPropietario(propietarioId)).withRel("mascotas-propietario"));

        if (Permisos.esGerente()) {
            modelo.add(linkTo(methodOn(MascotaController.class).eliminar(id)).withRel("eliminar"));
        }
        return modelo;
    }
}
