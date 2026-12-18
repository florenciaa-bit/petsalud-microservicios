package com.petsalud.comercio.controller;

import com.petsalud.comercio.dto.VentaRequest;
import com.petsalud.comercio.entity.Venta;
import com.petsalud.comercio.hateoas.VentaModelAssembler;
import com.petsalud.comercio.service.VentaService;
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
@RequestMapping("/api/ventas")
@Tag(name = "Ventas", description = "Compras de productos y servicios")
public class VentaController {

    private final VentaService ventaService;
    private final VentaModelAssembler assembler;

    public VentaController(VentaService ventaService, VentaModelAssembler assembler) {
        this.ventaService = ventaService;
        this.assembler = assembler;
    }

    @Operation(summary = "Registrar una compra", description = "Registra la compra en una sola transaccion: valida y descuenta stock, calcula el total, asigna 1 punto por cada $1.000, genera pedidos al proveedor si algun producto queda bajo el umbral y notifica al cliente. Un cliente solo compra a su nombre.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Venta registrada. La cabecera Location apunta al nuevo recurso"),
            @ApiResponse(responseCode = "400", description = "Lista vacia o mal formada", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":400,\"error\":\"Los datos enviados no son validos\"}"))),
            @ApiResponse(responseCode = "401", description = "Falta el token JWT o no es valido", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":401,\"error\":\"Autenticacion requerida\"}"))),
            @ApiResponse(responseCode = "403", description = "El usuario no es el cliente autenticado", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":403,\"error\":\"Acceso denegado\"}"))),
            @ApiResponse(responseCode = "404", description = "Algun producto no existe", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":404,\"error\":\"Producto no encontrado\"}"))),
            @ApiResponse(responseCode = "409", description = "Stock insuficiente", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":409,\"error\":\"Stock insuficiente para Bravecto 10-20 kg\"}")))
    })
    @io.swagger.v3.oas.annotations.parameters.RequestBody(description = "Productos comprados", required = true,
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = VentaRequest.class),
                    examples = @ExampleObject(name = "Compra", value = "{\"productosIds\":[1,1,3]}")))
    @PreAuthorize("hasAnyRole('EMPLEADO', 'GERENTE') or @acceso.esUsuario(authentication, #usuarioId)")
    @PostMapping
    public ResponseEntity<EntityModel<Venta>> realizar(
            @Parameter(description = "ID del cliente en ms-usuarios", example = "3") @RequestParam Long usuarioId,
            @Valid @RequestBody VentaRequest compra) {
        Venta venta = ventaService.realizar(usuarioId, compra.productosIds());
        EntityModel<Venta> modelo = assembler.toModel(venta);
        return ResponseEntity.created(modelo.getRequiredLink(IanaLinkRelations.SELF).toUri()).body(modelo);
    }

    @Operation(summary = "Listar todas las ventas", description = "Todas las ventas como coleccion HAL. Solo personal.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Coleccion de ventas"),
            @ApiResponse(responseCode = "401", description = "Falta el token JWT o no es valido", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":401,\"error\":\"Autenticacion requerida\"}"))),
            @ApiResponse(responseCode = "403", description = "Solo EMPLEADO o GERENTE", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":403,\"error\":\"Acceso denegado\"}")))
    })
    @PreAuthorize("hasAnyRole('EMPLEADO', 'GERENTE')")
    @GetMapping
    public ResponseEntity<CollectionModel<EntityModel<Venta>>> listar() {
        CollectionModel<EntityModel<Venta>> modelo = assembler.toCollectionModel(ventaService.listar());
        modelo.add(linkTo(methodOn(VentaController.class).listar()).withSelfRel());
        return ResponseEntity.ok(modelo);
    }

    @Operation(summary = "Obtener una venta", description = "Venta con enlaces al cliente, sus puntos y su historial de compras.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Venta encontrada"),
            @ApiResponse(responseCode = "401", description = "Falta el token JWT o no es valido", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":401,\"error\":\"Autenticacion requerida\"}"))),
            @ApiResponse(responseCode = "403", description = "La venta no pertenece al cliente autenticado", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":403,\"error\":\"Acceso denegado\"}"))),
            @ApiResponse(responseCode = "404", description = "La venta no existe", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":404,\"error\":\"Venta no encontrada\"}")))
    })
    @PreAuthorize("hasAnyRole('EMPLEADO', 'GERENTE') or @acceso.esDuenoVenta(authentication, #id)")
    @GetMapping("/{id}")
    public ResponseEntity<EntityModel<Venta>> obtener(@Parameter(description = "ID de la venta", example = "1") @PathVariable Long id) {
        return ventaService.obtener(id)
                .map(assembler::toModel)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @Operation(summary = "Historial de compras de un cliente", description = "Compras del cliente indicado.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Coleccion de ventas del cliente"),
            @ApiResponse(responseCode = "401", description = "Falta el token JWT o no es valido", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":401,\"error\":\"Autenticacion requerida\"}"))),
            @ApiResponse(responseCode = "403", description = "El usuario no es el cliente autenticado", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":403,\"error\":\"Acceso denegado\"}")))
    })
    @PreAuthorize("hasAnyRole('EMPLEADO', 'GERENTE') or @acceso.esUsuario(authentication, #usuarioId)")
    @GetMapping("/usuario/{usuarioId}")
    public ResponseEntity<CollectionModel<EntityModel<Venta>>> listarPorUsuario(@Parameter(description = "ID del cliente", example = "3") @PathVariable Long usuarioId) {
        CollectionModel<EntityModel<Venta>> modelo = assembler.toCollectionModel(ventaService.listarPorUsuario(usuarioId));
        modelo.add(linkTo(methodOn(VentaController.class).listarPorUsuario(usuarioId)).withSelfRel());
        return ResponseEntity.ok(modelo);
    }
}
