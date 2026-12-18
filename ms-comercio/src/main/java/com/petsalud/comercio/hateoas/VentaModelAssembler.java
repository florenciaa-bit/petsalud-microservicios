package com.petsalud.comercio.hateoas;

import com.petsalud.comercio.controller.ProductoController;
import com.petsalud.comercio.controller.RecompensaController;
import com.petsalud.comercio.controller.VentaController;
import com.petsalud.comercio.entity.Venta;
import com.petsalud.common.security.Permisos;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.server.RepresentationModelAssembler;
import org.springframework.stereotype.Component;

import static com.petsalud.common.hateoas.Enlaces.externo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

@Component
public class VentaModelAssembler implements RepresentationModelAssembler<Venta, EntityModel<Venta>> {

    @Override
    public EntityModel<Venta> toModel(Venta venta) {
        Long usuarioId = venta.getUsuarioId();
        EntityModel<Venta> modelo = EntityModel.of(venta,
                linkTo(methodOn(VentaController.class).obtener(venta.getId())).withSelfRel(),
                linkTo(methodOn(VentaController.class).listarPorUsuario(usuarioId)).withRel("ventas-usuario"),
                linkTo(methodOn(RecompensaController.class).totalPuntos(usuarioId)).withRel("puntos"),
                linkTo(methodOn(ProductoController.class).listar()).withRel("productos"),
                externo("cliente", "/api/usuarios/" + usuarioId));

        if (Permisos.esPersonal()) {
            modelo.add(linkTo(methodOn(VentaController.class).listar()).withRel("ventas"));
        }
        return modelo;
    }
}
