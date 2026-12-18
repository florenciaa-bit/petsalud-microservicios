package com.petsalud.comercio.controller;

import com.petsalud.comercio.entity.Producto;
import com.petsalud.comercio.hateoas.ProductoModelAssembler;
import com.petsalud.comercio.service.ProductoService;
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
@RequestMapping("/api/productos")
@Tag(name = "Productos", description = "Catalogo e inventario en tiempo real")
public class ProductoController {

    private final ProductoService productoService;
    private final ProductoModelAssembler assembler;

    public ProductoController(ProductoService productoService, ProductoModelAssembler assembler) {
        this.productoService = productoService;
        this.assembler = assembler;
    }

    @Operation(summary = "Agregar un producto", description = "Agrega un producto al catalogo. Si se crea con stock bajo el umbral, se genera de inmediato un pedido al proveedor. Solo GERENTE.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Producto creado. La cabecera Location apunta al nuevo recurso"),
            @ApiResponse(responseCode = "400", description = "Datos invalidos o texto con HTML", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":400,\"error\":\"Los datos enviados no son validos\"}"))),
            @ApiResponse(responseCode = "401", description = "Falta el token JWT o no es valido", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":401,\"error\":\"Autenticacion requerida\"}"))),
            @ApiResponse(responseCode = "403", description = "Solo GERENTE", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":403,\"error\":\"Acceso denegado\"}")))
    })
    @io.swagger.v3.oas.annotations.parameters.RequestBody(description = "Datos del producto", required = true,
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = Producto.class),
                    examples = @ExampleObject(name = "Alimento", value = "{\"nombre\":\"Royal Canin Adulto 3 kg\",\"descripcion\":\"Alimento para perros adultos\",\"precio\":15990,\"stock\":25,\"umbralStock\":5,\"categoria\":\"Alimentos\",\"sucursal\":\"Providencia\"}")))
    @PreAuthorize("hasRole('GERENTE')")
    @PostMapping
    public ResponseEntity<EntityModel<Producto>> agregar(@Valid @RequestBody Producto producto) {
        Producto nuevo = productoService.agregar(producto);
        EntityModel<Producto> modelo = assembler.toModel(nuevo);
        return ResponseEntity.created(modelo.getRequiredLink(IanaLinkRelations.SELF).toUri()).body(modelo);
    }

    @Operation(summary = "Listar el catalogo", description = "Todos los productos con su stock en tiempo real. Disponible para cualquier usuario autenticado.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Coleccion de productos"),
            @ApiResponse(responseCode = "401", description = "Falta el token JWT o no es valido", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":401,\"error\":\"Autenticacion requerida\"}")))
    })
    @PreAuthorize("isAuthenticated()")
    @GetMapping
    public ResponseEntity<CollectionModel<EntityModel<Producto>>> listar() {
        CollectionModel<EntityModel<Producto>> modelo = assembler.toCollectionModel(productoService.listar());
        modelo.add(linkTo(methodOn(ProductoController.class).listar()).withSelfRel());
        return ResponseEntity.ok(modelo);
    }

    @Operation(summary = "Obtener un producto", description = "Producto con sus enlaces. El personal ve ademas actualizar y, si el stock esta bajo el umbral, los pedidos pendientes.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Producto encontrado"),
            @ApiResponse(responseCode = "401", description = "Falta el token JWT o no es valido", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":401,\"error\":\"Autenticacion requerida\"}"))),
            @ApiResponse(responseCode = "404", description = "El producto no existe", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":404,\"error\":\"Producto no encontrado\"}")))
    })
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/{id}")
    public ResponseEntity<EntityModel<Producto>> obtener(@Parameter(description = "ID del producto", example = "1") @PathVariable Long id) {
        return productoService.obtener(id)
                .map(assembler::toModel)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @Operation(summary = "Actualizar un producto", description = "Reemplaza los datos del producto, incluido el stock. Si queda bajo el umbral se genera un pedido al proveedor. Solo personal.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Producto actualizado"),
            @ApiResponse(responseCode = "400", description = "Datos invalidos o texto con HTML", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":400,\"error\":\"Los datos enviados no son validos\"}"))),
            @ApiResponse(responseCode = "401", description = "Falta el token JWT o no es valido", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":401,\"error\":\"Autenticacion requerida\"}"))),
            @ApiResponse(responseCode = "403", description = "Solo EMPLEADO o GERENTE", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":403,\"error\":\"Acceso denegado\"}"))),
            @ApiResponse(responseCode = "404", description = "El producto no existe", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":404,\"error\":\"Producto no encontrado\"}")))
    })
    @io.swagger.v3.oas.annotations.parameters.RequestBody(description = "Nuevos datos del producto", required = true,
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = Producto.class),
                    examples = @ExampleObject(name = "Alimento", value = "{\"nombre\":\"Royal Canin Adulto 3 kg\",\"descripcion\":\"Alimento para perros adultos\",\"precio\":15990,\"stock\":25,\"umbralStock\":5,\"categoria\":\"Alimentos\",\"sucursal\":\"Providencia\"}")))
    @PreAuthorize("hasAnyRole('EMPLEADO', 'GERENTE')")
    @PutMapping("/{id}")
    public ResponseEntity<EntityModel<Producto>> actualizar(
            @Parameter(description = "ID del producto", example = "1") @PathVariable Long id,
            @Valid @RequestBody Producto producto) {
        return ResponseEntity.ok(assembler.toModel(productoService.actualizar(id, producto)));
    }

    @Operation(summary = "Eliminar un producto", description = "Elimina el producto. Si tiene ventas o pedidos asociados responde 409 para no romper el historial. Solo GERENTE.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Producto eliminado", content = @Content),
            @ApiResponse(responseCode = "401", description = "Falta el token JWT o no es valido", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":401,\"error\":\"Autenticacion requerida\"}"))),
            @ApiResponse(responseCode = "403", description = "Solo GERENTE", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":403,\"error\":\"Acceso denegado\"}"))),
            @ApiResponse(responseCode = "404", description = "El producto no existe", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":404,\"error\":\"Producto no encontrado\"}"))),
            @ApiResponse(responseCode = "409", description = "El producto tiene ventas o pedidos asociados", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":409,\"error\":\"La operacion entra en conflicto con datos existentes\"}")))
    })
    @PreAuthorize("hasRole('GERENTE')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@Parameter(description = "ID del producto", example = "1") @PathVariable Long id) {
        productoService.eliminar(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Listar productos por categoria", description = "Productos de la categoria indicada.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Coleccion de productos de la categoria"),
            @ApiResponse(responseCode = "401", description = "Falta el token JWT o no es valido", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":401,\"error\":\"Autenticacion requerida\"}")))
    })
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/categoria/{categoria}")
    public ResponseEntity<CollectionModel<EntityModel<Producto>>> listarPorCategoria(@Parameter(description = "Categoria", example = "Alimentos") @PathVariable String categoria) {
        CollectionModel<EntityModel<Producto>> modelo = assembler.toCollectionModel(productoService.listarPorCategoria(categoria));
        modelo.add(linkTo(methodOn(ProductoController.class).listarPorCategoria(categoria)).withSelfRel());
        return ResponseEntity.ok(modelo);
    }

    @Operation(summary = "Inventario de una sucursal", description = "Stock en tiempo real de la sucursal indicada.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Coleccion de productos de la sucursal"),
            @ApiResponse(responseCode = "401", description = "Falta el token JWT o no es valido", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":401,\"error\":\"Autenticacion requerida\"}")))
    })
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/sucursal/{sucursal}")
    public ResponseEntity<CollectionModel<EntityModel<Producto>>> listarPorSucursal(@Parameter(description = "Sucursal", example = "Providencia") @PathVariable String sucursal) {
        CollectionModel<EntityModel<Producto>> modelo = assembler.toCollectionModel(productoService.listarPorSucursal(sucursal));
        modelo.add(linkTo(methodOn(ProductoController.class).listarPorSucursal(sucursal)).withSelfRel());
        return ResponseEntity.ok(modelo);
    }

    @Operation(summary = "Productos con stock bajo", description = "Productos cuyo stock esta en o bajo su umbral. Solo personal.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Coleccion de productos con stock bajo"),
            @ApiResponse(responseCode = "401", description = "Falta el token JWT o no es valido", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":401,\"error\":\"Autenticacion requerida\"}"))),
            @ApiResponse(responseCode = "403", description = "Solo EMPLEADO o GERENTE", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":403,\"error\":\"Acceso denegado\"}")))
    })
    @PreAuthorize("hasAnyRole('EMPLEADO', 'GERENTE')")
    @GetMapping("/stock-bajo")
    public ResponseEntity<CollectionModel<EntityModel<Producto>>> listarStockBajo() {
        CollectionModel<EntityModel<Producto>> modelo = assembler.toCollectionModel(productoService.listarBajoUmbral());
        modelo.add(linkTo(methodOn(ProductoController.class).listarStockBajo()).withSelfRel());
        return ResponseEntity.ok(modelo);
    }
}
