package com.petsalud.clinica.entity;

import com.petsalud.common.validation.TextoSeguro;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.hateoas.server.core.Relation;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "expedientes_medicos")
@Relation(itemRelation = "expediente", collectionRelation = "expedientes")
@Schema(description = "Registro del historial clinico de una mascota")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ExpedienteMedico {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Schema(description = "Identificador", example = "1")
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "mascota_id")
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private Mascota mascota;

    @Column(nullable = false)
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Schema(description = "ID del veterinario que registra", example = "2")
    private Long veterinarioId;

    @Column(nullable = false)
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Schema(description = "Fecha del registro, asignada por el servidor", example = "2026-12-20T11:00:00")
    private LocalDateTime fecha;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Schema(description = "Tipo de registro", example = "VACUNA")
    private TipoRegistro tipo;

    @TextoSeguro
    @Size(max = 255)
    @Schema(description = "Descripcion de la atencion", example = "Vacuna antirrabica anual")
    private String descripcion;

    @TextoSeguro
    @Size(max = 255)
    @Schema(description = "Diagnostico", example = "Sano")
    private String diagnostico;

    @TextoSeguro
    @Size(max = 255)
    @Schema(description = "Tratamiento indicado", example = "Sin tratamiento")
    private String tratamiento;

    @TextoSeguro
    @Size(max = 500)
    @Schema(description = "Resultado de laboratorio, si corresponde", example = "Hemograma normal")
    private String resultadoLaboratorio;

    @Schema(description = "Fecha del proximo control, vacuna o desparasitacion", example = "2027-12-20")
    private LocalDate proximoControl;

    @JsonIgnore
    private boolean recordatorioEnviado;
}
