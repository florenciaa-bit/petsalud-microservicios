package com.petsalud.comercio.controller;

import com.petsalud.comercio.dto.ProductoVendido;
import com.petsalud.comercio.dto.VentasCategoria;
import com.petsalud.comercio.service.ReporteService;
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
@RequestMapping("/api/reportes")
@Tag(name = "Reportes", description = "Productos mas demandados y tendencias de compra")
public class ReporteController {

    private final ReporteService reporteService;

    public ReporteController(ReporteService reporteService) {
        this.reporteService = reporteService;
    }

    @Operation(summary = "Productos mas vendidos", description = "Ranking de productos por unidades vendidas, con sus ingresos. Solo GERENTE.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Ranking de productos"),
            @ApiResponse(responseCode = "400", description = "top fuera del rango 1 a 50", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":400,\"error\":\"Los datos enviados no son validos\"}"))),
            @ApiResponse(responseCode = "401", description = "Falta el token JWT o no es valido", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":401,\"error\":\"Autenticacion requerida\"}"))),
            @ApiResponse(responseCode = "403", description = "Solo GERENTE", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":403,\"error\":\"Acceso denegado\"}")))
    })
    @PreAuthorize("hasRole('GERENTE')")
    @GetMapping("/productos-mas-vendidos")
    public ResponseEntity<CollectionModel<EntityModel<ProductoVendido>>> productosMasVendidos(
            @Parameter(description = "Cantidad de productos del ranking (1 a 50)", example = "5") @RequestParam(defaultValue = "5") int top) {
        List<EntityModel<ProductoVendido>> filas = reporteService.productosMasVendidos(top).stream()
                .map(p -> EntityModel.of(p,
                        linkTo(methodOn(ProductoController.class).obtener(p.productoId())).withRel("producto")))
                .toList();
        return ResponseEntity.ok(CollectionModel.of(filas,
                linkTo(methodOn(ReporteController.class).productosMasVendidos(top)).withSelfRel(),
                linkTo(methodOn(ReporteController.class).tendencias()).withRel("tendencias")));
    }

    @Operation(summary = "Tendencias por categoria", description = "Unidades e ingresos por categoria, ordenados por ingresos. Solo GERENTE.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Ventas por categoria"),
            @ApiResponse(responseCode = "401", description = "Falta el token JWT o no es valido", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":401,\"error\":\"Autenticacion requerida\"}"))),
            @ApiResponse(responseCode = "403", description = "Solo GERENTE", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":403,\"error\":\"Acceso denegado\"}")))
    })
    @PreAuthorize("hasRole('GERENTE')")
    @GetMapping("/tendencias")
    public ResponseEntity<CollectionModel<EntityModel<VentasCategoria>>> tendencias() {
        List<EntityModel<VentasCategoria>> filas = reporteService.ventasPorCategoria().stream()
                .map(c -> EntityModel.of(c,
                        linkTo(methodOn(ProductoController.class).listarPorCategoria(c.categoria())).withRel("productos")))
                .toList();
        return ResponseEntity.ok(CollectionModel.of(filas,
                linkTo(methodOn(ReporteController.class).tendencias()).withSelfRel(),
                linkTo(methodOn(ReporteController.class).productosMasVendidos(5)).withRel("productos-mas-vendidos")));
    }
}
