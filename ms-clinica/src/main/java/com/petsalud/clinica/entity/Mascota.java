package com.petsalud.clinica.entity;

import com.petsalud.common.validation.TextoSeguro;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.hateoas.server.core.Relation;

import java.time.LocalDate;

@Entity
@Table(name = "mascotas")
@Relation(itemRelation = "mascota", collectionRelation = "mascotas")
@Schema(description = "Mascota registrada por un cliente")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Mascota {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Schema(description = "Identificador", example = "1")
    private Long id;

    @NotBlank
    @TextoSeguro
    @Size(max = 100)
    @Column(nullable = false)
    @Schema(description = "Nombre de la mascota", example = "Luna")
    private String nombre;

    @NotBlank
    @TextoSeguro
    @Size(max = 50)
    @Column(nullable = false)
    @Schema(description = "Especie", example = "Perro")
    private String especie;

    @TextoSeguro
    @Size(max = 50)
    @Schema(description = "Raza", example = "Mestiza")
    private String raza;

    @PastOrPresent
    @Schema(description = "Fecha de nacimiento", example = "2021-05-10")
    private LocalDate fechaNacimiento;

    @TextoSeguro
    @Size(max = 20)
    @Schema(description = "Sexo", example = "Hembra")
    private String sexo;

    // Referencia al usuario en ms-usuarios: cada microservicio tiene su propia base de datos
    @Column(nullable = false)
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Schema(description = "ID del propietario en ms-usuarios", example = "3")
    private Long propietarioId;
}
