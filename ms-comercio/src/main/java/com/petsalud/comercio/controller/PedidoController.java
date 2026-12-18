package com.petsalud.comercio.controller;

import com.petsalud.comercio.entity.PedidoProveedor;
import com.petsalud.comercio.hateoas.PedidoModelAssembler;
import com.petsalud.comercio.service.PedidoService;
import com.petsalud.common.web.ErrorRespuesta;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.IanaLinkRelations;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

@RestController
@RequestMapping("/api/pedidos")
@Tag(name = "Pedidos a proveedores", description = "Reposicion automatica de inventario")
public class PedidoController {

    private final PedidoService pedidoService;
    private final PedidoModelAssembler assembler;

    public PedidoController(PedidoService pedidoService, PedidoModelAssembler assembler) {
        this.pedidoService = pedidoService;
        this.assembler = assembler;
    }

    @Operation(summary = "Listar pedidos a proveedores", description = "Pedidos generados automaticamente al bajar el stock. Con soloPendientes=true muestra solo los que faltan por recibir. Solo personal.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Coleccion de pedidos"),
            @ApiResponse(responseCode = "401", description = "Falta el token JWT o no es valido", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":401,\"error\":\"Autenticacion requerida\"}"))),
            @ApiResponse(responseCode = "403", description = "Solo EMPLEADO o GERENTE", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":403,\"error\":\"Acceso denegado\"}")))
    })
    @PreAuthorize("hasAnyRole('EMPLEADO', 'GERENTE')")
    @GetMapping
    public ResponseEntity<CollectionModel<EntityModel<PedidoProveedor>>> listar(
            @Parameter(description = "Solo pendientes", example = "true") @RequestParam(defaultValue = "false") boolean soloPendientes) {
        List<PedidoProveedor> lista = soloPendientes ? pedidoService.listarPendientes() : pedidoService.listar();
        CollectionModel<EntityModel<PedidoProveedor>> modelo = assembler.toCollectionModel(lista);
        modelo.add(linkTo(methodOn(PedidoController.class).listar(soloPendientes)).withSelfRel());
        return ResponseEntity.ok(modelo);
    }

    @Operation(summary = "Obtener un pedido", description = "Pedido con enlace al producto y, si esta pendiente, a la accion recibir. Solo personal.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Pedido encontrado"),
            @ApiResponse(responseCode = "401", description = "Falta el token JWT o no es valido", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":401,\"error\":\"Autenticacion requerida\"}"))),
            @ApiResponse(responseCode = "403", description = "Solo EMPLEADO o GERENTE", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":403,\"error\":\"Acceso denegado\"}"))),
            @ApiResponse(responseCode = "404", description = "El pedido no existe", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":404,\"error\":\"Pedido no encontrado\"}")))
    })
    @PreAuthorize("hasAnyRole('EMPLEADO', 'GERENTE')")
    @GetMapping("/{id}")
    public ResponseEntity<EntityModel<PedidoProveedor>> obtener(@Parameter(description = "ID del pedido", example = "1") @PathVariable Long id) {
        return pedidoService.obtener(id)
                .map(assembler::toModel)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @Operation(summary = "Recibir un pedido", description = "Registra la llegada de la mercaderia y suma las unidades al stock del producto. Solo personal.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Pedido recibido y stock actualizado"),
            @ApiResponse(responseCode = "401", description = "Falta el token JWT o no es valido", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":401,\"error\":\"Autenticacion requerida\"}"))),
            @ApiResponse(responseCode = "403", description = "Solo EMPLEADO o GERENTE", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":403,\"error\":\"Acceso denegado\"}"))),
            @ApiResponse(responseCode = "404", description = "El pedido no existe", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":404,\"error\":\"Pedido no encontrado\"}"))),
            @ApiResponse(responseCode = "409", description = "El pedido ya fue recibido", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":409,\"error\":\"El pedido ya fue recibido\"}")))
    })
    @PreAuthorize("hasAnyRole('EMPLEADO', 'GERENTE')")
    @PutMapping("/{id}/recibir")
    public ResponseEntity<EntityModel<PedidoProveedor>> recibir(@Parameter(description = "ID del pedido", example = "1") @PathVariable Long id) {
        return ResponseEntity.ok(assembler.toModel(pedidoService.recibir(id)));
    }
}
