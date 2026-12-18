package com.petsalud.usuarios.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;
import org.springframework.hateoas.server.core.Relation;

@Entity
@Table(name = "usuarios")
@Relation(itemRelation = "usuario", collectionRelation = "usuarios")
@Schema(description = "Usuario de la plataforma (cliente, empleado o gerente)")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Schema(description = "Identificador", example = "3")
    private Long id;

    @Column(nullable = false, unique = true)
    @Schema(description = "Correo electronico", example = "cliente@mail.cl")
    private String email;

    // Hash BCrypt: nunca se serializa en las respuestas
    @JsonIgnore
    @ToString.Exclude
    @Column(nullable = false)
    private String password;

    @Column(nullable = false)
    @Schema(description = "Nombre", example = "Ana")
    private String nombre;

    @Column(nullable = false)
    @Schema(description = "Apellido", example = "Perez")
    private String apellido;

    @Schema(description = "Telefono", example = "+56912345678")
    private String telefono;

    @Schema(description = "Direccion", example = "Av. Providencia 1234, Santiago")
    private String direccion;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Schema(description = "Rol del usuario", example = "CLIENTE")
    private Rol rol;
}
