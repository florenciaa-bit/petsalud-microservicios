package com.petsalud.comercio.hateoas;

import com.petsalud.comercio.controller.PedidoController;
import com.petsalud.comercio.controller.ProductoController;
import com.petsalud.comercio.entity.EstadoPedido;
import com.petsalud.comercio.entity.PedidoProveedor;
import com.petsalud.common.security.Permisos;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.server.RepresentationModelAssembler;
import org.springframework.stereotype.Component;

import static com.petsalud.common.hateoas.Enlaces.externo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

@Component
public class PedidoModelAssembler implements RepresentationModelAssembler<PedidoProveedor, EntityModel<PedidoProveedor>> {

    @Override
    public EntityModel<PedidoProveedor> toModel(PedidoProveedor pedido) {
        EntityModel<PedidoProveedor> modelo = EntityModel.of(pedido,
                linkTo(methodOn(PedidoController.class).obtener(pedido.getId())).withSelfRel(),
                linkTo(methodOn(ProductoController.class).obtener(pedido.getProducto().getId())).withRel("producto"),
                linkTo(methodOn(PedidoController.class).listar(false)).withRel("pedidos"));

        if (pedido.getEstado() == EstadoPedido.PENDIENTE) {
            modelo.add(linkTo(methodOn(PedidoController.class).recibir(pedido.getId())).withRel("recibir"));
        }
        return modelo;
    }
}
