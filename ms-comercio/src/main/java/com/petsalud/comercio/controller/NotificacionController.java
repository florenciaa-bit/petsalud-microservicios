package com.petsalud.comercio.controller;

import com.petsalud.comercio.dto.CampanaRequest;
import com.petsalud.comercio.dto.NotificacionRequest;
import com.petsalud.comercio.entity.Notificacion;
import com.petsalud.comercio.hateoas.NotificacionModelAssembler;
import com.petsalud.comercio.service.NotificacionService;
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
@RequestMapping("/api/notificaciones")
@Tag(name = "Notificaciones", description = "Promociones, campanas de adopcion, eventos y recordatorios de salud")
public class NotificacionController {

    private final NotificacionService notificacionService;
    private final NotificacionModelAssembler assembler;

    public NotificacionController(NotificacionService notificacionService, NotificacionModelAssembler assembler) {
        this.notificacionService = notificacionService;
        this.assembler = assembler;
    }

    @Operation(summary = "Enviar una notificacion", description = "Envia un mensaje a un usuario. Lo usa ms-clinica (rol SERVICIO) para los recordatorios automaticos y el personal para avisos individuales.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Notificacion creada"),
            @ApiResponse(responseCode = "400", description = "Datos invalidos o texto con HTML", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":400,\"error\":\"Los datos enviados no son validos\"}"))),
            @ApiResponse(responseCode = "401", description = "Falta el token JWT o no es valido", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":401,\"error\":\"Autenticacion requerida\"}"))),
            @ApiResponse(responseCode = "403", description = "Solo SERVICIO, EMPLEADO o GERENTE", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":403,\"error\":\"Acceso denegado\"}")))
    })
    @io.swagger.v3.oas.annotations.parameters.RequestBody(description = "Mensaje", required = true,
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = NotificacionRequest.class),
                    examples = @ExampleObject(name = "Recordatorio", value = "{\"mensaje\":\"Recuerde su cita del 20 de diciembre\",\"tipo\":\"Recordatorio\"}")))
    @PreAuthorize("hasAnyRole('SERVICIO', 'EMPLEADO', 'GERENTE')")
    @PostMapping("/usuario/{usuarioId}")
    public ResponseEntity<EntityModel<Notificacion>> enviar(
            @Parameter(description = "ID del destinatario", example = "3") @PathVariable Long usuarioId,
            @Valid @RequestBody NotificacionRequest datos) {
        Notificacion notificacion = notificacionService.enviar(usuarioId, datos.mensaje(), datos.tipo());
        EntityModel<Notificacion> modelo = assembler.toModel(notificacion);
        return ResponseEntity.created(modelo.getRequiredLink(IanaLinkRelations.SELF).toUri()).body(modelo);
    }

    @Operation(summary = "Enviar una campana", description = "Envia el mismo mensaje a varios usuarios: promociones, campanas de adopcion o eventos. Solo GERENTE.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Notificaciones creadas"),
            @ApiResponse(responseCode = "400", description = "Datos invalidos o texto con HTML", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":400,\"error\":\"Los datos enviados no son validos\"}"))),
            @ApiResponse(responseCode = "401", description = "Falta el token JWT o no es valido", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":401,\"error\":\"Autenticacion requerida\"}"))),
            @ApiResponse(responseCode = "403", description = "Solo GERENTE", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":403,\"error\":\"Acceso denegado\"}")))
    })
    @io.swagger.v3.oas.annotations.parameters.RequestBody(description = "Campana", required = true,
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = CampanaRequest.class),
                    examples = @ExampleObject(name = "Adopcion", value = "{\"usuarioIds\":[3,4],\"mensaje\":\"Este sabado: campana de adopcion en sucursal Providencia\",\"tipo\":\"Campana de adopcion\"}")))
    @PreAuthorize("hasRole('GERENTE')")
    @PostMapping("/campana")
    public ResponseEntity<CollectionModel<EntityModel<Notificacion>>> enviarCampana(@Valid @RequestBody CampanaRequest campana) {
        CollectionModel<EntityModel<Notificacion>> modelo = assembler.toCollectionModel(notificacionService.enviarCampana(campana));
        return ResponseEntity.status(201).body(modelo);
    }

    @Operation(summary = "Obtener una notificacion", description = "Notificacion con su enlace para marcarla como leida, si aun no lo esta.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Notificacion encontrada"),
            @ApiResponse(responseCode = "401", description = "Falta el token JWT o no es valido", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":401,\"error\":\"Autenticacion requerida\"}"))),
            @ApiResponse(responseCode = "403", description = "La notificacion no pertenece al usuario autenticado", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":403,\"error\":\"Acceso denegado\"}"))),
            @ApiResponse(responseCode = "404", description = "La notificacion no existe", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":404,\"error\":\"Notificacion no encontrada\"}")))
    })
    @PreAuthorize("hasAnyRole('EMPLEADO', 'GERENTE') or @acceso.esDuenoNotificacion(authentication, #id)")
    @GetMapping("/{id}")
    public ResponseEntity<EntityModel<Notificacion>> obtener(@Parameter(description = "ID de la notificacion", example = "1") @PathVariable Long id) {
        return notificacionService.obtener(id)
                .map(assembler::toModel)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @Operation(summary = "Bandeja de un usuario", description = "Notificaciones del usuario, de la mas reciente a la mas antigua. Con soloNoLeidas=true devuelve solo las pendientes.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Coleccion de notificaciones"),
            @ApiResponse(responseCode = "401", description = "Falta el token JWT o no es valido", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":401,\"error\":\"Autenticacion requerida\"}"))),
            @ApiResponse(responseCode = "403", description = "El usuario no es el autenticado", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":403,\"error\":\"Acceso denegado\"}")))
    })
    @PreAuthorize("hasAnyRole('EMPLEADO', 'GERENTE') or @acceso.esUsuario(authentication, #usuarioId)")
    @GetMapping("/usuario/{usuarioId}")
    public ResponseEntity<CollectionModel<EntityModel<Notificacion>>> listarPorUsuario(
            @Parameter(description = "ID del usuario", example = "3") @PathVariable Long usuarioId,
            @Parameter(description = "Solo las no leidas", example = "false") @RequestParam(defaultValue = "false") boolean soloNoLeidas) {
        List<Notificacion> lista = soloNoLeidas ? notificacionService.listarNoLeidas(usuarioId)
                : notificacionService.listarPorUsuario(usuarioId);
        CollectionModel<EntityModel<Notificacion>> modelo = assembler.toCollectionModel(lista);
        modelo.add(linkTo(methodOn(NotificacionController.class).listarPorUsuario(usuarioId, soloNoLeidas)).withSelfRel());
        return ResponseEntity.ok(modelo);
    }

    @Operation(summary = "Marcar como leida", description = "Marca la notificacion como leida.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Notificacion actualizada"),
            @ApiResponse(responseCode = "401", description = "Falta el token JWT o no es valido", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":401,\"error\":\"Autenticacion requerida\"}"))),
            @ApiResponse(responseCode = "403", description = "La notificacion no pertenece al usuario autenticado", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":403,\"error\":\"Acceso denegado\"}"))),
            @ApiResponse(responseCode = "404", description = "La notificacion no existe", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":404,\"error\":\"Notificacion no encontrada\"}")))
    })
    @PreAuthorize("hasAnyRole('EMPLEADO', 'GERENTE') or @acceso.esDuenoNotificacion(authentication, #id)")
    @PutMapping("/{id}/leida")
    public ResponseEntity<EntityModel<Notificacion>> marcarLeida(@Parameter(description = "ID de la notificacion", example = "1") @PathVariable Long id) {
        return ResponseEntity.ok(assembler.toModel(notificacionService.marcarLeida(id)));
    }

    @Operation(summary = "Eliminar una notificacion", description = "Elimina la notificacion. Solo GERENTE.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Notificacion eliminada", content = @Content),
            @ApiResponse(responseCode = "401", description = "Falta el token JWT o no es valido", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":401,\"error\":\"Autenticacion requerida\"}"))),
            @ApiResponse(responseCode = "403", description = "Solo GERENTE", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":403,\"error\":\"Acceso denegado\"}"))),
            @ApiResponse(responseCode = "404", description = "La notificacion no existe", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":404,\"error\":\"Notificacion no encontrada\"}")))
    })
    @PreAuthorize("hasRole('GERENTE')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@Parameter(description = "ID de la notificacion", example = "1") @PathVariable Long id) {
        notificacionService.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
