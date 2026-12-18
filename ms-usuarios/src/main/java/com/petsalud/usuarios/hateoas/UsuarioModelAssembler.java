package com.petsalud.usuarios.hateoas;

import com.petsalud.common.security.Permisos;
import com.petsalud.usuarios.controller.UsuarioController;
import com.petsalud.usuarios.entity.Usuario;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.server.RepresentationModelAssembler;
import org.springframework.stereotype.Component;

import static com.petsalud.common.hateoas.Enlaces.externo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

/** Enlaces del perfil: acciones propias y recursos del cliente en los otros microservicios. */
@Component
public class UsuarioModelAssembler implements RepresentationModelAssembler<Usuario, EntityModel<Usuario>> {

    @Override
    public EntityModel<Usuario> toModel(Usuario usuario) {
        Long id = usuario.getId();
        EntityModel<Usuario> modelo = EntityModel.of(usuario,
                linkTo(methodOn(UsuarioController.class).obtener(id)).withSelfRel(),
                linkTo(methodOn(UsuarioController.class).actualizar(id, null)).withRel("actualizar"));

        // Recursos que viven en ms-clinica y ms-comercio, enlazados a traves del gateway
        modelo.add(externo("mascotas", "/api/mascotas/propietario/" + id));
        modelo.add(externo("ventas", "/api/ventas/usuario/" + id));
        modelo.add(externo("recompensas", "/api/recompensas/usuario/" + id));
        modelo.add(externo("notificaciones", "/api/notificaciones/usuario/" + id));

        if (Permisos.esGerente()) {
            modelo.add(linkTo(methodOn(UsuarioController.class).cambiarRol(id, null)).withRel("cambiar-rol"));
            modelo.add(linkTo(methodOn(UsuarioController.class).listar()).withRel("usuarios"));
        }
        return modelo;
    }
}
