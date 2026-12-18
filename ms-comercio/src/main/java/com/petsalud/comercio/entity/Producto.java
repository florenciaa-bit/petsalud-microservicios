package com.petsalud.comercio.entity;

import com.petsalud.common.validation.TextoSeguro;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.*;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.hateoas.server.core.Relation;

import java.math.BigDecimal;

@Entity
@Table(name = "productos")
@Relation(itemRelation = "producto", collectionRelation = "productos")
@Schema(description = "Producto o servicio del catalogo de la clinica")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Producto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Schema(description = "Identificador", example = "1")
    private Long id;

    @NotBlank
    @TextoSeguro
    @Size(max = 120)
    @Column(nullable = false)
    @Schema(description = "Nombre", example = "Royal Canin Adulto 3 kg")
    private String nombre;

    @TextoSeguro
    @Size(max = 255)
    @Schema(description = "Descripcion", example = "Alimento balanceado para perros adultos")
    private String descripcion;

    @NotNull
    @DecimalMin("0")
    @Column(nullable = false)
    @Schema(description = "Precio en pesos", example = "15990")
    private BigDecimal precio;

    @NotNull
    @Min(0)
    @Column(nullable = false)
    @Schema(description = "Unidades disponibles", example = "25")
    private Integer stock;

    @NotNull
    @Min(0)
    @Column(nullable = false)
    @Schema(description = "Stock minimo: al llegar a este valor se genera un pedido al proveedor", example = "5")
    private Integer umbralStock;

    @NotBlank
    @TextoSeguro
    @Size(max = 60)
    @Column(nullable = false)
    @Schema(description = "Categoria", example = "Alimentos")
    private String categoria;

    @NotBlank
    @TextoSeguro
    @Size(max = 60)
    @Column(nullable = false)
    @Schema(description = "Sucursal donde esta el stock", example = "Providencia")
    private String sucursal;

    public boolean bajoUmbral() {
        return stock != null && umbralStock != null && stock <= umbralStock;
    }
}
