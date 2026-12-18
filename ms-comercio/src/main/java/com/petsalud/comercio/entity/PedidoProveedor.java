package com.petsalud.comercio.entity;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.hateoas.server.core.Relation;

import java.time.LocalDateTime;

@Entity
@Table(name = "pedidos_proveedor")
@Relation(itemRelation = "pedido", collectionRelation = "pedidos")
@Schema(description = "Pedido de reposicion generado automaticamente cuando el stock baja del umbral")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PedidoProveedor {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Schema(description = "Identificador", example = "1")
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "producto_id")
    private Producto producto;

    @Column(nullable = false)
    @Schema(description = "Unidades pedidas", example = "15")
    private Integer cantidad;

    @Column(nullable = false)
    @Schema(description = "Fecha del pedido", example = "2026-12-20T12:00:00")
    private LocalDateTime fecha;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Schema(description = "Estado del pedido", example = "PENDIENTE")
    private EstadoPedido estado;

    @Schema(description = "Fecha de recepcion", example = "2026-12-23T10:00:00")
    private LocalDateTime fechaRecepcion;
}
