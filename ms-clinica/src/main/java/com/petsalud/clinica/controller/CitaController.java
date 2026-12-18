package com.petsalud.clinica.controller;

import com.petsalud.clinica.entity.Cita;
import com.petsalud.clinica.hateoas.CitaModelAssembler;
import com.petsalud.clinica.service.CitaService;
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

import com.petsalud.common.validation.TextoSeguro;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.List;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

@RestController
@RequestMapping("/api/citas")
@Tag(name = "Citas", description = "Agendamiento y seguimiento de citas veterinarias")
public class CitaController {

    private final CitaService citaService;
    private final CitaModelAssembler assembler;

    public CitaController(CitaService citaService, CitaModelAssembler assembler) {
        this.citaService = citaService;
        this.assembler = assembler;
    }

    @Operation(summary = "Agendar una cita", description = "Crea una cita en estado Agendada. Valida que la fecha sea futura, que el veterinario tenga rol EMPLEADO en ms-usuarios y que no tenga otra cita a menos de 30 minutos. Un cliente solo agenda para sus mascotas.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Cita creada. La cabecera Location apunta al nuevo recurso"),
            @ApiResponse(responseCode = "400", description = "Fecha pasada o mal formada, veterinario sin rol EMPLEADO o texto con HTML", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":400,\"error\":\"Los datos enviados no son validos\"}"))),
            @ApiResponse(responseCode = "401", description = "Falta el token JWT o no es valido", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":401,\"error\":\"Autenticacion requerida\"}"))),
            @ApiResponse(responseCode = "403", description = "La mascota no pertenece al cliente autenticado", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":403,\"error\":\"Acceso denegado\"}"))),
            @ApiResponse(responseCode = "404", description = "La mascota o el veterinario no existen", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":404,\"error\":\"Mascota no encontrada\"}"))),
            @ApiResponse(responseCode = "409", description = "El veterinario ya tiene una cita en ese horario", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":409,\"error\":\"El veterinario ya tiene una cita en ese horario\"}"))),
            @ApiResponse(responseCode = "503", description = "Otro microservicio no respondio", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":503,\"error\":\"Servicio no disponible\"}")))
    })
    @PreAuthorize("hasAnyRole('EMPLEADO', 'GERENTE') or @acceso.esDuenoMascota(authentication, #mascotaId)")
    @PostMapping
    public ResponseEntity<EntityModel<Cita>> agendar(
            @Parameter(description = "ID de la mascota", example = "1") @RequestParam Long mascotaId,
            @Parameter(description = "ID del veterinario (usuario con rol EMPLEADO)", example = "2") @RequestParam Long veterinarioId,
            @Parameter(description = "Fecha y hora en formato ISO 8601", example = "2026-12-28T10:30:00") @RequestParam String fechaHora,
            @Parameter(description = "Motivo de la consulta, sin HTML", example = "Control anual y vacuna") @RequestParam @TextoSeguro @Size(max = 255) String motivo) {
        Cita cita = citaService.agendar(mascotaId, veterinarioId, LocalDateTime.parse(fechaHora), motivo);
        EntityModel<Cita> modelo = assembler.toModel(cita);
        return ResponseEntity.created(modelo.getRequiredLink(IanaLinkRelations.SELF).toUri()).body(modelo);
    }

    @Operation(summary = "Listar todas las citas", description = "Todas las citas de la clinica como coleccion HAL. Solo personal.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Coleccion de citas"),
            @ApiResponse(responseCode = "401", description = "Falta el token JWT o no es valido", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":401,\"error\":\"Autenticacion requerida\"}"))),
            @ApiResponse(responseCode = "403", description = "Solo EMPLEADO o GERENTE", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":403,\"error\":\"Acceso denegado\"}")))
    })
    @PreAuthorize("hasAnyRole('EMPLEADO', 'GERENTE')")
    @GetMapping
    public ResponseEntity<CollectionModel<EntityModel<Cita>>> listar() {
        CollectionModel<EntityModel<Cita>> modelo = assembler.toCollectionModel(citaService.listar());
        modelo.add(linkTo(methodOn(CitaController.class).listar()).withSelfRel());
        return ResponseEntity.ok(modelo);
    }

    @Operation(summary = "Obtener una cita", description = "Cita con enlaces a la mascota, su historial y las acciones disponibles segun el rol.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Cita encontrada"),
            @ApiResponse(responseCode = "401", description = "Falta el token JWT o no es valido", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":401,\"error\":\"Autenticacion requerida\"}"))),
            @ApiResponse(responseCode = "403", description = "La cita no pertenece al cliente autenticado", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":403,\"error\":\"Acceso denegado\"}"))),
            @ApiResponse(responseCode = "404", description = "La cita no existe", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":404,\"error\":\"Cita no encontrada\"}")))
    })
    @PreAuthorize("hasAnyRole('EMPLEADO', 'GERENTE') or @acceso.esDuenoCita(authentication, #id)")
    @GetMapping("/{id}")
    public ResponseEntity<EntityModel<Cita>> obtener(@Parameter(description = "ID de la cita", example = "1") @PathVariable Long id) {
        return citaService.obtener(id)
                .map(assembler::toModel)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @Operation(summary = "Actualizar el estado de una cita", description = "Cambia el estado a Agendada, Confirmada, Completada o Cancelada. Solo personal.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Cita actualizada"),
            @ApiResponse(responseCode = "400", description = "Estado invalido", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":400,\"error\":\"Los datos enviados no son validos\"}"))),
            @ApiResponse(responseCode = "401", description = "Falta el token JWT o no es valido", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":401,\"error\":\"Autenticacion requerida\"}"))),
            @ApiResponse(responseCode = "403", description = "Solo EMPLEADO o GERENTE", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":403,\"error\":\"Acceso denegado\"}"))),
            @ApiResponse(responseCode = "404", description = "La cita no existe", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":404,\"error\":\"Cita no encontrada\"}")))
    })
    @PreAuthorize("hasAnyRole('EMPLEADO', 'GERENTE')")
    @PutMapping("/{id}/estado")
    public ResponseEntity<EntityModel<Cita>> actualizarEstado(
            @Parameter(description = "ID de la cita", example = "1") @PathVariable Long id,
            @Parameter(description = "Nuevo estado", example = "Completada") @RequestParam @TextoSeguro @Size(max = 30) String estado) {
        return ResponseEntity.ok(assembler.toModel(citaService.actualizarEstado(id, estado)));
    }

    @Operation(summary = "Cancelar una cita", description = "Marca la cita como Cancelada sin borrarla, para conservar el historial. Disponible para el dueno de la mascota y el personal.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Cita cancelada"),
            @ApiResponse(responseCode = "401", description = "Falta el token JWT o no es valido", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":401,\"error\":\"Autenticacion requerida\"}"))),
            @ApiResponse(responseCode = "403", description = "La cita no pertenece al cliente autenticado", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":403,\"error\":\"Acceso denegado\"}"))),
            @ApiResponse(responseCode = "404", description = "La cita no existe", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":404,\"error\":\"Cita no encontrada\"}")))
    })
    @PreAuthorize("hasAnyRole('EMPLEADO', 'GERENTE') or @acceso.esDuenoCita(authentication, #id)")
    @PutMapping("/{id}/cancelar")
    public ResponseEntity<EntityModel<Cita>> cancelar(@Parameter(description = "ID de la cita", example = "1") @PathVariable Long id) {
        return ResponseEntity.ok(assembler.toModel(citaService.cancelar(id)));
    }

    @Operation(summary = "Listar citas de una mascota", description = "Historial de citas de la mascota indicada.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Coleccion de citas de la mascota"),
            @ApiResponse(responseCode = "401", description = "Falta el token JWT o no es valido", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":401,\"error\":\"Autenticacion requerida\"}"))),
            @ApiResponse(responseCode = "403", description = "La mascota no pertenece al cliente autenticado", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":403,\"error\":\"Acceso denegado\"}")))
    })
    @PreAuthorize("hasAnyRole('EMPLEADO', 'GERENTE') or @acceso.esDuenoMascota(authentication, #mascotaId)")
    @GetMapping("/mascota/{mascotaId}")
    public ResponseEntity<CollectionModel<EntityModel<Cita>>> listarPorMascota(@Parameter(description = "ID de la mascota", example = "1") @PathVariable Long mascotaId) {
        CollectionModel<EntityModel<Cita>> modelo = assembler.toCollectionModel(citaService.listarPorMascota(mascotaId));
        modelo.add(linkTo(methodOn(CitaController.class).listarPorMascota(mascotaId)).withSelfRel());
        return ResponseEntity.ok(modelo);
    }

    @Operation(summary = "Agenda de un veterinario", description = "Citas asignadas al veterinario indicado. Solo personal.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Coleccion de citas del veterinario"),
            @ApiResponse(responseCode = "401", description = "Falta el token JWT o no es valido", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":401,\"error\":\"Autenticacion requerida\"}"))),
            @ApiResponse(responseCode = "403", description = "Solo EMPLEADO o GERENTE", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":403,\"error\":\"Acceso denegado\"}")))
    })
    @PreAuthorize("hasAnyRole('EMPLEADO', 'GERENTE')")
    @GetMapping("/veterinario/{veterinarioId}")
    public ResponseEntity<CollectionModel<EntityModel<Cita>>> listarPorVeterinario(@Parameter(description = "ID del veterinario", example = "2") @PathVariable Long veterinarioId) {
        CollectionModel<EntityModel<Cita>> modelo = assembler.toCollectionModel(citaService.listarPorVeterinario(veterinarioId));
        modelo.add(linkTo(methodOn(CitaController.class).listarPorVeterinario(veterinarioId)).withSelfRel());
        return ResponseEntity.ok(modelo);
    }

    @Operation(summary = "Listar citas entre fechas", description = "Citas dentro del rango indicado, para revisar disponibilidad. Solo personal.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Coleccion de citas del rango"),
            @ApiResponse(responseCode = "400", description = "Fechas mal formadas o fin anterior al inicio", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":400,\"error\":\"Los datos enviados no son validos\"}"))),
            @ApiResponse(responseCode = "401", description = "Falta el token JWT o no es valido", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":401,\"error\":\"Autenticacion requerida\"}"))),
            @ApiResponse(responseCode = "403", description = "Solo EMPLEADO o GERENTE", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":403,\"error\":\"Acceso denegado\"}")))
    })
    @PreAuthorize("hasAnyRole('EMPLEADO', 'GERENTE')")
    @GetMapping("/entre-fechas")
    public ResponseEntity<CollectionModel<EntityModel<Cita>>> listarEntreFechas(
            @Parameter(description = "Inicio del rango, ISO 8601", example = "2026-12-01T00:00:00") @RequestParam String inicio,
            @Parameter(description = "Fin del rango, ISO 8601", example = "2026-12-31T23:59:59") @RequestParam String fin) {
        List<Cita> citas = citaService.listarEntreFechas(LocalDateTime.parse(inicio), LocalDateTime.parse(fin));
        CollectionModel<EntityModel<Cita>> modelo = assembler.toCollectionModel(citas);
        modelo.add(linkTo(methodOn(CitaController.class).listarEntreFechas(inicio, fin)).withSelfRel());
        return ResponseEntity.ok(modelo);
    }
}
