package com.petsalud.comercio.controller;

import com.petsalud.comercio.dto.PuntosTotales;
import com.petsalud.comercio.entity.Recompensa;
import com.petsalud.comercio.hateoas.RecompensaModelAssembler;
import com.petsalud.comercio.service.RecompensaService;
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
@RequestMapping("/api/recompensas")
@Tag(name = "Recompensas", description = "Programa de puntos y recompensas")
public class RecompensaController {

    private final RecompensaService recompensaService;
    private final RecompensaModelAssembler assembler;

    public RecompensaController(RecompensaService recompensaService, RecompensaModelAssembler assembler) {
        this.recompensaService = recompensaService;
        this.assembler = assembler;
    }

    @Operation(summary = "Asignar puntos manualmente", description = "Bonificacion de puntos fuera de una compra (por ejemplo, por participar en una campana). Las compras asignan puntos automaticamente. Solo GERENTE.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Recompensa creada"),
            @ApiResponse(responseCode = "400", description = "Puntos invalidos o texto con HTML", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":400,\"error\":\"Los datos enviados no son validos\"}"))),
            @ApiResponse(responseCode = "401", description = "Falta el token JWT o no es valido", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":401,\"error\":\"Autenticacion requerida\"}"))),
            @ApiResponse(responseCode = "403", description = "Solo GERENTE", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":403,\"error\":\"Acceso denegado\"}")))
    })
    @io.swagger.v3.oas.annotations.parameters.RequestBody(description = "Puntos y motivo", required = true,
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = Recompensa.class),
                    examples = @ExampleObject(name = "Bonificacion", value = "{\"puntos\":100,\"descripcion\":\"Participacion en campana de adopcion\"}")))
    @PreAuthorize("hasRole('GERENTE')")
    @PostMapping("/usuario/{usuarioId}")
    public ResponseEntity<EntityModel<Recompensa>> asignar(
            @Parameter(description = "ID del cliente", example = "3") @PathVariable Long usuarioId,
            @Valid @RequestBody Recompensa datos) {
        Recompensa recompensa = recompensaService.asignar(usuarioId, datos.getPuntos(), datos.getDescripcion());
        EntityModel<Recompensa> modelo = assembler.toModel(recompensa);
        return ResponseEntity.created(modelo.getRequiredLink(IanaLinkRelations.SELF).toUri()).body(modelo);
    }

    @Operation(summary = "Obtener una recompensa", description = "Recompensa con enlaces al saldo y al historial del cliente.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Recompensa encontrada"),
            @ApiResponse(responseCode = "401", description = "Falta el token JWT o no es valido", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":401,\"error\":\"Autenticacion requerida\"}"))),
            @ApiResponse(responseCode = "403", description = "La recompensa no pertenece al cliente autenticado", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":403,\"error\":\"Acceso denegado\"}"))),
            @ApiResponse(responseCode = "404", description = "La recompensa no existe", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":404,\"error\":\"Recompensa no encontrada\"}")))
    })
    @PreAuthorize("hasAnyRole('EMPLEADO', 'GERENTE') or @acceso.esDuenoRecompensa(authentication, #id)")
    @GetMapping("/{id}")
    public ResponseEntity<EntityModel<Recompensa>> obtener(@Parameter(description = "ID de la recompensa", example = "1") @PathVariable Long id) {
        return recompensaService.obtener(id)
                .map(assembler::toModel)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @Operation(summary = "Historial de puntos de un cliente", description = "Recompensas del cliente indicado.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Coleccion de recompensas"),
            @ApiResponse(responseCode = "401", description = "Falta el token JWT o no es valido", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":401,\"error\":\"Autenticacion requerida\"}"))),
            @ApiResponse(responseCode = "403", description = "El usuario no es el cliente autenticado", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":403,\"error\":\"Acceso denegado\"}")))
    })
    @PreAuthorize("hasAnyRole('EMPLEADO', 'GERENTE') or @acceso.esUsuario(authentication, #usuarioId)")
    @GetMapping("/usuario/{usuarioId}")
    public ResponseEntity<CollectionModel<EntityModel<Recompensa>>> listarPorUsuario(@Parameter(description = "ID del cliente", example = "3") @PathVariable Long usuarioId) {
        CollectionModel<EntityModel<Recompensa>> modelo = assembler.toCollectionModel(recompensaService.listarPorUsuario(usuarioId));
        modelo.add(linkTo(methodOn(RecompensaController.class).listarPorUsuario(usuarioId)).withSelfRel());
        return ResponseEntity.ok(modelo);
    }

    @Operation(summary = "Saldo de puntos", description = "Suma de los puntos acumulados por el cliente.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Saldo de puntos"),
            @ApiResponse(responseCode = "401", description = "Falta el token JWT o no es valido", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":401,\"error\":\"Autenticacion requerida\"}"))),
            @ApiResponse(responseCode = "403", description = "El usuario no es el cliente autenticado", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":403,\"error\":\"Acceso denegado\"}")))
    })
    @PreAuthorize("hasAnyRole('EMPLEADO', 'GERENTE') or @acceso.esUsuario(authentication, #usuarioId)")
    @GetMapping("/usuario/{usuarioId}/total")
    public ResponseEntity<EntityModel<PuntosTotales>> totalPuntos(@Parameter(description = "ID del cliente", example = "3") @PathVariable Long usuarioId) {
        PuntosTotales total = new PuntosTotales(usuarioId, recompensaService.totalPuntos(usuarioId));
        return ResponseEntity.ok(EntityModel.of(total,
                linkTo(methodOn(RecompensaController.class).totalPuntos(usuarioId)).withSelfRel(),
                linkTo(methodOn(RecompensaController.class).listarPorUsuario(usuarioId)).withRel("recompensas-usuario")));
    }

    @Operation(summary = "Eliminar una recompensa", description = "Elimina la recompensa. Solo GERENTE.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Recompensa eliminada", content = @Content),
            @ApiResponse(responseCode = "401", description = "Falta el token JWT o no es valido", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":401,\"error\":\"Autenticacion requerida\"}"))),
            @ApiResponse(responseCode = "403", description = "Solo GERENTE", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":403,\"error\":\"Acceso denegado\"}"))),
            @ApiResponse(responseCode = "404", description = "La recompensa no existe", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":404,\"error\":\"Recompensa no encontrada\"}")))
    })
    @PreAuthorize("hasRole('GERENTE')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@Parameter(description = "ID de la recompensa", example = "1") @PathVariable Long id) {
        recompensaService.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
