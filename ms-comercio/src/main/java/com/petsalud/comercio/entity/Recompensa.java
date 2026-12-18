package com.petsalud.comercio.entity;

import com.petsalud.common.validation.TextoSeguro;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.*;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.hateoas.server.core.Relation;

import java.time.LocalDateTime;

@Entity
@Table(name = "recompensas")
@Relation(itemRelation = "recompensa", collectionRelation = "recompensas")
@Schema(description = "Puntos de fidelizacion asignados a un cliente")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Recompensa {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Schema(description = "Identificador", example = "1")
    private Long id;

    @Column(nullable = false)
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Schema(description = "ID del cliente en ms-usuarios", example = "3")
    private Long usuarioId;

    @NotNull
    @Min(1)
    @Column(nullable = false)
    @Schema(description = "Puntos asignados", example = "100")
    private Integer puntos;

    @TextoSeguro
    @Size(max = 255)
    @Schema(description = "Motivo", example = "Puntos por compra")
    private String descripcion;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Schema(description = "Fecha de asignacion", example = "2026-12-20T12:00:00")
    private LocalDateTime fecha;
}
