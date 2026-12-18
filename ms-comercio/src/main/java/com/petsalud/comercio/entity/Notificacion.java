package com.petsalud.comercio.entity;

import com.petsalud.common.validation.TextoSeguro;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.hateoas.server.core.Relation;

import java.time.LocalDateTime;

@Entity
@Table(name = "notificaciones")
@Relation(itemRelation = "notificacion", collectionRelation = "notificaciones")
@Schema(description = "Mensaje enviado a un usuario: promociones, campanas, eventos o recordatorios")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Notificacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Schema(description = "Identificador", example = "1")
    private Long id;

    @Column(nullable = false)
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Schema(description = "ID del destinatario en ms-usuarios", example = "3")
    private Long usuarioId;

    @NotBlank
    @TextoSeguro
    @Size(max = 500)
    @Column(nullable = false)
    @Schema(description = "Contenido", example = "Recuerde su cita del 20 de diciembre")
    private String mensaje;

    @NotBlank
    @TextoSeguro
    @Size(max = 50)
    @Schema(description = "Tipo: Promocion, Campana de adopcion, Evento, Recordatorio, Compra", example = "Promocion")
    private String tipo;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Schema(description = "Fecha de envio", example = "2026-12-19T09:00:00")
    private LocalDateTime fecha;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Schema(description = "Indica si fue leida", example = "false")
    private boolean leida;
}
