package com.petsalud.clinica.controller;

import com.petsalud.clinica.dto.ResultadoRecordatorios;
import com.petsalud.clinica.service.RecordatorioService;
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
@RequestMapping("/api/recordatorios")
@Tag(name = "Recordatorios", description = "Recordatorios automaticos de citas, vacunas, controles y desparasitaciones")
public class RecordatorioController {

    private final RecordatorioService recordatorioService;

    public RecordatorioController(RecordatorioService recordatorioService) {
        this.recordatorioService = recordatorioService;
    }

    @Operation(summary = "Ejecutar recordatorios ahora", description = "La tarea se ejecuta sola todos los dias a las 08:00. Este endpoint permite lanzarla manualmente: notifica las citas de las proximas 24 horas y los controles de los proximos dias. Solo GERENTE.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Resumen de recordatorios enviados"),
            @ApiResponse(responseCode = "401", description = "Falta el token JWT o no es valido", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":401,\"error\":\"Autenticacion requerida\"}"))),
            @ApiResponse(responseCode = "403", description = "Solo GERENTE", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":403,\"error\":\"Acceso denegado\"}")))
    })
    @PreAuthorize("hasRole('GERENTE')")
    @PostMapping("/ejecutar")
    public ResponseEntity<EntityModel<ResultadoRecordatorios>> ejecutar() {
        return ResponseEntity.ok(EntityModel.of(recordatorioService.ejecutar(),
                linkTo(methodOn(RecordatorioController.class).ejecutar()).withSelfRel(),
                linkTo(methodOn(CitaController.class).listar()).withRel("citas")));
    }
}
