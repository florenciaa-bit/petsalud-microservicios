package com.petsalud.clinica.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.hateoas.server.core.Relation;

import java.time.LocalDateTime;

@Entity
@Table(name = "citas")
@Relation(itemRelation = "cita", collectionRelation = "citas")
@Schema(description = "Cita veterinaria agendada para una mascota")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Cita {

    public static final String AGENDADA = "Agendada";
    public static final String CANCELADA = "Cancelada";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Schema(description = "Identificador", example = "1")
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "mascota_id")
    private Mascota mascota;

    @Column(nullable = false)
    @Schema(description = "ID del veterinario (usuario EMPLEADO en ms-usuarios)", example = "2")
    private Long veterinarioId;

    @Column(nullable = false)
    @Schema(description = "Fecha y hora de la cita (ISO 8601)", example = "2026-12-20T10:30:00")
    private LocalDateTime fechaHora;

    @Column(nullable = false)
    @Schema(description = "Estado: Agendada, Confirmada, Completada o Cancelada", example = "Agendada")
    private String estado;

    @Schema(description = "Motivo de la consulta", example = "Control anual y vacuna")
    private String motivo;

    @JsonIgnore
    private boolean recordatorioEnviado;
}
