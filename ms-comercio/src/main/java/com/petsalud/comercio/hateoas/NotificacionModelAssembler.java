package com.petsalud.comercio.hateoas;

import com.petsalud.comercio.controller.NotificacionController;
import com.petsalud.comercio.entity.Notificacion;
import com.petsalud.common.security.Permisos;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.server.RepresentationModelAssembler;
import org.springframework.stereotype.Component;

import static com.petsalud.common.hateoas.Enlaces.externo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

@Component
public class NotificacionModelAssembler implements RepresentationModelAssembler<Notificacion, EntityModel<Notificacion>> {

    @Override
    public EntityModel<Notificacion> toModel(Notificacion notificacion) {
        Long id = notificacion.getId();
        EntityModel<Notificacion> modelo = EntityModel.of(notificacion,
                linkTo(methodOn(NotificacionController.class).obtener(id)).withSelfRel(),
                linkTo(methodOn(NotificacionController.class).listarPorUsuario(notificacion.getUsuarioId(), false))
                        .withRel("notificaciones-usuario"));

        // La accion solo se ofrece mientras tenga sentido
        if (!notificacion.isLeida()) {
            modelo.add(linkTo(methodOn(NotificacionController.class).marcarLeida(id)).withRel("marcar-leida"));
        }
        if (Permisos.esGerente()) {
            modelo.add(linkTo(methodOn(NotificacionController.class).eliminar(id)).withRel("eliminar"));
        }
        return modelo;
    }
}
