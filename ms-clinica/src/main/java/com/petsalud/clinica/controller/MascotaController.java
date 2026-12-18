package com.petsalud.clinica.controller;

import com.petsalud.clinica.entity.Mascota;
import com.petsalud.clinica.hateoas.MascotaModelAssembler;
import com.petsalud.clinica.service.MascotaService;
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
@RequestMapping("/api/mascotas")
@Tag(name = "Mascotas", description = "Registro y consulta de mascotas")
public class MascotaController {

    private final MascotaService mascotaService;
    private final MascotaModelAssembler assembler;

    public MascotaController(MascotaService mascotaService, MascotaModelAssembler assembler) {
        this.mascotaService = mascotaService;
        this.assembler = assembler;
    }

    @Operation(summary = "Registrar una mascota", description = "Registra una mascota para el propietario indicado. Antes consulta a ms-usuarios que el propietario exista y sea cliente. Un cliente solo registra mascotas a su nombre.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Mascota registrada. La cabecera Location apunta al nuevo recurso"),
            @ApiResponse(responseCode = "400", description = "Datos invalidos, texto con HTML o propietario que no es cliente", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":400,\"error\":\"Los datos enviados no son validos\"}"))),
            @ApiResponse(responseCode = "401", description = "Falta el token JWT o no es valido", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":401,\"error\":\"Autenticacion requerida\"}"))),
            @ApiResponse(responseCode = "403", description = "El propietario no es el cliente autenticado", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":403,\"error\":\"Acceso denegado\"}"))),
            @ApiResponse(responseCode = "404", description = "El propietario no existe", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":404,\"error\":\"Usuario no encontrado\"}"))),
            @ApiResponse(responseCode = "503", description = "Otro microservicio no respondio", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":503,\"error\":\"Servicio no disponible\"}")))
    })
    @io.swagger.v3.oas.annotations.parameters.RequestBody(description = "Datos de la mascota", required = true,
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = Mascota.class),
                    examples = @ExampleObject(name = "Perro", value = "{\"nombre\":\"Luna\",\"especie\":\"Perro\",\"raza\":\"Mestiza\",\"fechaNacimiento\":\"2021-05-10\",\"sexo\":\"Hembra\"}")))
    @PreAuthorize("hasAnyRole('EMPLEADO', 'GERENTE') or @acceso.esUsuario(authentication, #propietarioId)")
    @PostMapping("/propietario/{propietarioId}")
    public ResponseEntity<EntityModel<Mascota>> registrar(
            @Parameter(description = "ID del propietario en ms-usuarios", example = "3") @PathVariable Long propietarioId,
            @Valid @RequestBody Mascota mascota) {
        Mascota nueva = mascotaService.registrar(mascota, propietarioId);
        EntityModel<Mascota> modelo = assembler.toModel(nueva);
        return ResponseEntity.created(modelo.getRequiredLink(IanaLinkRelations.SELF).toUri()).body(modelo);
    }

    @Operation(summary = "Obtener una mascota", description = "Mascota con enlaces a su propietario, citas, historial clinico y a la accion de agendar una cita.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Mascota encontrada"),
            @ApiResponse(responseCode = "401", description = "Falta el token JWT o no es valido", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":401,\"error\":\"Autenticacion requerida\"}"))),
            @ApiResponse(responseCode = "403", description = "La mascota no pertenece al cliente autenticado", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":403,\"error\":\"Acceso denegado\"}"))),
            @ApiResponse(responseCode = "404", description = "La mascota no existe", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":404,\"error\":\"Mascota no encontrada\"}")))
    })
    @PreAuthorize("hasAnyRole('EMPLEADO', 'GERENTE') or @acceso.esDuenoMascota(authentication, #id)")
    @GetMapping("/{id}")
    public ResponseEntity<EntityModel<Mascota>> obtener(@Parameter(description = "ID de la mascota", example = "1") @PathVariable Long id) {
        return mascotaService.obtener(id)
                .map(assembler::toModel)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @Operation(summary = "Actualizar una mascota", description = "Reemplaza los datos de la mascota. El propietario no se puede cambiar.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Mascota actualizada"),
            @ApiResponse(responseCode = "400", description = "Datos de entrada invalidos", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":400,\"error\":\"Los datos enviados no son validos\"}"))),
            @ApiResponse(responseCode = "401", description = "Falta el token JWT o no es valido", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":401,\"error\":\"Autenticacion requerida\"}"))),
            @ApiResponse(responseCode = "403", description = "La mascota no pertenece al cliente autenticado", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":403,\"error\":\"Acceso denegado\"}"))),
            @ApiResponse(responseCode = "404", description = "La mascota no existe", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":404,\"error\":\"Mascota no encontrada\"}")))
    })
    @io.swagger.v3.oas.annotations.parameters.RequestBody(description = "Nuevos datos de la mascota", required = true,
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = Mascota.class),
                    examples = @ExampleObject(name = "Perro", value = "{\"nombre\":\"Luna\",\"especie\":\"Perro\",\"raza\":\"Mestiza\",\"fechaNacimiento\":\"2021-05-10\",\"sexo\":\"Hembra\"}")))
    @PreAuthorize("hasAnyRole('EMPLEADO', 'GERENTE') or @acceso.esDuenoMascota(authentication, #id)")
    @PutMapping("/{id}")
    public ResponseEntity<EntityModel<Mascota>> actualizar(
            @Parameter(description = "ID de la mascota", example = "1") @PathVariable Long id,
            @Valid @RequestBody Mascota mascota) {
        return ResponseEntity.ok(assembler.toModel(mascotaService.actualizar(id, mascota)));
    }

    @Operation(summary = "Eliminar una mascota", description = "Elimina la mascota. Solo GERENTE.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Mascota eliminada", content = @Content),
            @ApiResponse(responseCode = "401", description = "Falta el token JWT o no es valido", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":401,\"error\":\"Autenticacion requerida\"}"))),
            @ApiResponse(responseCode = "403", description = "Solo GERENTE", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":403,\"error\":\"Acceso denegado\"}"))),
            @ApiResponse(responseCode = "404", description = "La mascota no existe", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":404,\"error\":\"Mascota no encontrada\"}")))
    })
    @PreAuthorize("hasRole('GERENTE')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@Parameter(description = "ID de la mascota", example = "1") @PathVariable Long id) {
        mascotaService.eliminar(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Listar mascotas de un propietario", description = "Mascotas registradas por el propietario indicado.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Coleccion de mascotas"),
            @ApiResponse(responseCode = "401", description = "Falta el token JWT o no es valido", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":401,\"error\":\"Autenticacion requerida\"}"))),
            @ApiResponse(responseCode = "403", description = "El propietario no es el cliente autenticado", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":403,\"error\":\"Acceso denegado\"}")))
    })
    @PreAuthorize("hasAnyRole('EMPLEADO', 'GERENTE') or @acceso.esUsuario(authentication, #propietarioId)")
    @GetMapping("/propietario/{propietarioId}")
    public ResponseEntity<CollectionModel<EntityModel<Mascota>>> listarPorPropietario(@Parameter(description = "ID del propietario", example = "3") @PathVariable Long propietarioId) {
        CollectionModel<EntityModel<Mascota>> modelo = assembler.toCollectionModel(mascotaService.listarPorPropietario(propietarioId));
        modelo.add(linkTo(methodOn(MascotaController.class).listarPorPropietario(propietarioId)).withSelfRel());
        return ResponseEntity.ok(modelo);
    }
}
