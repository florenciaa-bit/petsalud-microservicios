package com.petsalud.comercio.hateoas;

import com.petsalud.comercio.controller.PedidoController;
import com.petsalud.comercio.controller.ProductoController;
import com.petsalud.comercio.controller.VentaController;
import com.petsalud.comercio.entity.Producto;
import com.petsalud.common.security.Permisos;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.server.RepresentationModelAssembler;
import org.springframework.stereotype.Component;

import static com.petsalud.common.hateoas.Enlaces.externo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

@Component
public class ProductoModelAssembler implements RepresentationModelAssembler<Producto, EntityModel<Producto>> {

    @Override
    public EntityModel<Producto> toModel(Producto producto) {
        Long id = producto.getId();
        EntityModel<Producto> modelo = EntityModel.of(producto,
                linkTo(methodOn(ProductoController.class).obtener(id)).withSelfRel(),
                linkTo(methodOn(ProductoController.class).listarPorCategoria(producto.getCategoria())).withRel("misma-categoria"),
                linkTo(methodOn(ProductoController.class).listarPorSucursal(producto.getSucursal())).withRel("inventario-sucursal"),
                linkTo(methodOn(ProductoController.class).listar()).withRel("productos"),
                linkTo(methodOn(VentaController.class).realizar(null, null)).withRel("comprar"));

        if (Permisos.esPersonal()) {
            modelo.add(linkTo(methodOn(ProductoController.class).actualizar(id, null)).withRel("actualizar"));
            if (producto.bajoUmbral()) {
                modelo.add(linkTo(methodOn(PedidoController.class).listar(true)).withRel("pedidos-pendientes"));
            }
        }
        if (Permisos.esGerente()) {
            modelo.add(linkTo(methodOn(ProductoController.class).eliminar(id)).withRel("eliminar"));
        }
        return modelo;
    }
}
