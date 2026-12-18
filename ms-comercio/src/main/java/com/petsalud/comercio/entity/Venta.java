package com.petsalud.comercio.entity;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.hateoas.server.core.Relation;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "ventas")
@Relation(itemRelation = "venta", collectionRelation = "ventas")
@Schema(description = "Venta de productos a un cliente")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Venta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Schema(description = "Identificador", example = "1")
    private Long id;

    @Column(nullable = false)
    @Schema(description = "ID del cliente en ms-usuarios", example = "3")
    private Long usuarioId;

    @Column(nullable = false)
    @Schema(description = "Fecha de la venta", example = "2026-12-20T12:00:00")
    private LocalDateTime fecha;

    @Column(nullable = false)
    @Schema(description = "Total en pesos", example = "15990")
    private BigDecimal total;

    @Schema(description = "Puntos de fidelizacion ganados", example = "15")
    private Integer puntosGanados;

    // Un producto repetido representa mas de una unidad
    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(name = "venta_productos",
            joinColumns = @JoinColumn(name = "venta_id"),
            inverseJoinColumns = @JoinColumn(name = "producto_id"))
    @Builder.Default
    private List<Producto> productos = new ArrayList<>();
}
