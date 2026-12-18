package com.petsalud.comercio.hateoas;

import com.petsalud.comercio.controller.RecompensaController;
import com.petsalud.comercio.entity.Recompensa;
import com.petsalud.common.security.Permisos;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.server.RepresentationModelAssembler;
import org.springframework.stereotype.Component;

import static com.petsalud.common.hateoas.Enlaces.externo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

@Component
public class RecompensaModelAssembler implements RepresentationModelAssembler<Recompensa, EntityModel<Recompensa>> {

    @Override
    public EntityModel<Recompensa> toModel(Recompensa recompensa) {
        Long usuarioId = recompensa.getUsuarioId();
        EntityModel<Recompensa> modelo = EntityModel.of(recompensa,
                linkTo(methodOn(RecompensaController.class).obtener(recompensa.getId())).withSelfRel(),
                linkTo(methodOn(RecompensaController.class).listarPorUsuario(usuarioId)).withRel("recompensas-usuario"),
                linkTo(methodOn(RecompensaController.class).totalPuntos(usuarioId)).withRel("puntos"),
                externo("cliente", "/api/usuarios/" + usuarioId));

        if (Permisos.esGerente()) {
            modelo.add(linkTo(methodOn(RecompensaController.class).eliminar(recompensa.getId())).withRel("eliminar"));
        }
        return modelo;
    }
}
