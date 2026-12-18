package com.petsalud.clinica.controller;

import com.petsalud.clinica.entity.ExpedienteMedico;
import com.petsalud.clinica.hateoas.ExpedienteMedicoModelAssembler;
import com.petsalud.clinica.service.ExpedienteMedicoService;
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
@RequestMapping("/api/expedientes")
@Tag(name = "Expedientes medicos", description = "Historial clinico: diagnosticos, vacunas, tratamientos y laboratorio")
public class ExpedienteMedicoController {

    private final ExpedienteMedicoService expedienteService;
    private final ExpedienteMedicoModelAssembler assembler;

    public ExpedienteMedicoController(ExpedienteMedicoService expedienteService, ExpedienteMedicoModelAssembler assembler) {
        this.expedienteService = expedienteService;
        this.assembler = assembler;
    }

    @Operation(summary = "Agregar un registro al historial", description = "Crea un registro clinico (consulta, vacuna, desparasitacion, laboratorio, tratamiento o cirugia). Si incluye proximoControl, el sistema enviara un recordatorio automatico al propietario. Solo personal.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Registro creado. La cabecera Location apunta al nuevo recurso"),
            @ApiResponse(responseCode = "400", description = "Datos invalidos, texto con HTML o veterinario sin rol EMPLEADO", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":400,\"error\":\"Los datos enviados no son validos\"}"))),
            @ApiResponse(responseCode = "401", description = "Falta el token JWT o no es valido", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":401,\"error\":\"Autenticacion requerida\"}"))),
            @ApiResponse(responseCode = "403", description = "Solo EMPLEADO o GERENTE", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":403,\"error\":\"Acceso denegado\"}"))),
            @ApiResponse(responseCode = "404", description = "La mascota no existe", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":404,\"error\":\"Mascota no encontrada\"}"))),
            @ApiResponse(responseCode = "503", description = "Otro microservicio no respondio", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":503,\"error\":\"Servicio no disponible\"}")))
    })
    @io.swagger.v3.oas.annotations.parameters.RequestBody(description = "Datos clinicos del registro", required = true,
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ExpedienteMedico.class),
                    examples = @ExampleObject(name = "Vacuna", value = "{\"tipo\":\"VACUNA\",\"descripcion\":\"Vacuna antirrabica anual\",\"diagnostico\":\"Sano\",\"tratamiento\":\"Sin tratamiento\",\"proximoControl\":\"2027-12-20\"}")))
    @PreAuthorize("hasAnyRole('EMPLEADO', 'GERENTE')")
    @PostMapping
    public ResponseEntity<EntityModel<ExpedienteMedico>> agregar(
            @Parameter(description = "ID de la mascota", example = "1") @RequestParam Long mascotaId,
            @Parameter(description = "ID del veterinario", example = "2") @RequestParam Long veterinarioId,
            @Valid @RequestBody ExpedienteMedico registro) {
        ExpedienteMedico nuevo = expedienteService.agregar(mascotaId, veterinarioId, registro);
        EntityModel<ExpedienteMedico> modelo = assembler.toModel(nuevo);
        return ResponseEntity.created(modelo.getRequiredLink(IanaLinkRelations.SELF).toUri()).body(modelo);
    }

    @Operation(summary = "Listar todos los expedientes", description = "Todos los registros clinicos como coleccion HAL. Solo personal.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Coleccion de registros clinicos"),
            @ApiResponse(responseCode = "401", description = "Falta el token JWT o no es valido", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":401,\"error\":\"Autenticacion requerida\"}"))),
            @ApiResponse(responseCode = "403", description = "Solo EMPLEADO o GERENTE", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":403,\"error\":\"Acceso denegado\"}")))
    })
    @PreAuthorize("hasAnyRole('EMPLEADO', 'GERENTE')")
    @GetMapping
    public ResponseEntity<CollectionModel<EntityModel<ExpedienteMedico>>> listar() {
        CollectionModel<EntityModel<ExpedienteMedico>> modelo = assembler.toCollectionModel(expedienteService.listar());
        modelo.add(linkTo(methodOn(ExpedienteMedicoController.class).listar()).withSelfRel());
        return ResponseEntity.ok(modelo);
    }

    @Operation(summary = "Obtener un registro clinico", description = "Registro con enlaces a la mascota, su historial completo y sus citas.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Registro encontrado"),
            @ApiResponse(responseCode = "401", description = "Falta el token JWT o no es valido", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":401,\"error\":\"Autenticacion requerida\"}"))),
            @ApiResponse(responseCode = "403", description = "El registro no pertenece a una mascota del cliente", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":403,\"error\":\"Acceso denegado\"}"))),
            @ApiResponse(responseCode = "404", description = "El registro no existe", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":404,\"error\":\"Registro no encontrado\"}")))
    })
    @PreAuthorize("hasAnyRole('EMPLEADO', 'GERENTE') or @acceso.esDuenoExpediente(authentication, #id)")
    @GetMapping("/{id}")
    public ResponseEntity<EntityModel<ExpedienteMedico>> obtener(@Parameter(description = "ID del registro", example = "1") @PathVariable Long id) {
        return expedienteService.obtener(id)
                .map(assembler::toModel)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @Operation(summary = "Historial clinico de una mascota", description = "Registros clinicos de la mascota, del mas reciente al mas antiguo.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Coleccion de registros de la mascota"),
            @ApiResponse(responseCode = "401", description = "Falta el token JWT o no es valido", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":401,\"error\":\"Autenticacion requerida\"}"))),
            @ApiResponse(responseCode = "403", description = "La mascota no pertenece al cliente autenticado", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":403,\"error\":\"Acceso denegado\"}")))
    })
    @PreAuthorize("hasAnyRole('EMPLEADO', 'GERENTE') or @acceso.esDuenoMascota(authentication, #mascotaId)")
    @GetMapping("/mascota/{mascotaId}")
    public ResponseEntity<CollectionModel<EntityModel<ExpedienteMedico>>> listarPorMascota(@Parameter(description = "ID de la mascota", example = "1") @PathVariable Long mascotaId) {
        CollectionModel<EntityModel<ExpedienteMedico>> modelo = assembler.toCollectionModel(expedienteService.listarPorMascota(mascotaId));
        modelo.add(linkTo(methodOn(ExpedienteMedicoController.class).listarPorMascota(mascotaId)).withSelfRel());
        return ResponseEntity.ok(modelo);
    }

    @Operation(summary = "Eliminar un registro clinico", description = "Elimina el registro. Solo GERENTE.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Registro eliminado", content = @Content),
            @ApiResponse(responseCode = "401", description = "Falta el token JWT o no es valido", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":401,\"error\":\"Autenticacion requerida\"}"))),
            @ApiResponse(responseCode = "403", description = "Solo GERENTE", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":403,\"error\":\"Acceso denegado\"}"))),
            @ApiResponse(responseCode = "404", description = "El registro no existe", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":404,\"error\":\"Registro no encontrado\"}")))
    })
    @PreAuthorize("hasRole('GERENTE')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@Parameter(description = "ID del registro", example = "1") @PathVariable Long id) {
        expedienteService.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
