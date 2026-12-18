package com.petsalud.usuarios.controller;

import com.petsalud.usuarios.dto.CambioRolRequest;
import com.petsalud.usuarios.dto.RegistroRequest;
import com.petsalud.usuarios.dto.UsuarioActualizacionRequest;
import com.petsalud.usuarios.dto.UsuarioResumen;
import com.petsalud.usuarios.entity.Usuario;
import com.petsalud.usuarios.hateoas.UsuarioModelAssembler;
import com.petsalud.usuarios.service.UsuarioService;
import com.petsalud.common.web.ErrorRespuesta;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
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
@RequestMapping("/api/usuarios")
@Tag(name = "Usuarios", description = "Registro, perfiles y administracion de roles")
public class UsuarioController {

    private final UsuarioService usuarioService;
    private final UsuarioModelAssembler assembler;

    public UsuarioController(UsuarioService usuarioService, UsuarioModelAssembler assembler) {
        this.usuarioService = usuarioService;
        this.assembler = assembler;
    }

    @Operation(summary = "Registrar un cliente", description = "Registro publico. Siempre crea un usuario con rol CLIENTE, aunque se envie otro rol. La clave se guarda con BCrypt y nunca se devuelve.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Cliente creado. Incluye el enlace para iniciar sesion"),
            @ApiResponse(responseCode = "400", description = "Datos invalidos o correo ya registrado", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":400,\"error\":\"Los datos enviados no son validos\"}")))
    })
    @io.swagger.v3.oas.annotations.parameters.RequestBody(description = "Datos del nuevo cliente", required = true,
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = RegistroRequest.class),
                    examples = @ExampleObject(name = "Cliente nuevo", value = "{\"email\":\"cliente@mail.cl\",\"password\":\"Clave2026x\",\"nombre\":\"Ana\",\"apellido\":\"Perez\",\"telefono\":\"+56912345678\",\"direccion\":\"Av. Providencia 1234, Santiago\"}")))
    @SecurityRequirements
    @PostMapping("/registro")
    public ResponseEntity<EntityModel<Usuario>> registrar(@Valid @RequestBody RegistroRequest datos) {
        Usuario nuevo = usuarioService.registrar(datos);
        // Respuesta publica: solo el recurso creado y el siguiente paso, iniciar sesion
        EntityModel<Usuario> modelo = EntityModel.of(nuevo,
                linkTo(methodOn(UsuarioController.class).obtener(nuevo.getId())).withSelfRel(),
                linkTo(AuthController.class).slash("login").withRel("login"));
        return ResponseEntity.created(modelo.getRequiredLink(IanaLinkRelations.SELF).toUri()).body(modelo);
    }

    @Operation(summary = "Obtener un usuario", description = "Perfil con enlaces a sus mascotas, ventas, recompensas y notificaciones en los otros microservicios.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Usuario encontrado"),
            @ApiResponse(responseCode = "401", description = "Falta el token JWT o no es valido", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":401,\"error\":\"Autenticacion requerida\"}"))),
            @ApiResponse(responseCode = "403", description = "Un cliente solo puede ver su propio perfil", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":403,\"error\":\"Acceso denegado\"}"))),
            @ApiResponse(responseCode = "404", description = "El usuario no existe", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":404,\"error\":\"Usuario no encontrado\"}")))
    })
    @PreAuthorize("hasAnyRole('EMPLEADO', 'GERENTE') or @acceso.esUsuario(authentication, #id)")
    @GetMapping("/{id}")
    public ResponseEntity<EntityModel<Usuario>> obtener(@Parameter(description = "ID del usuario", example = "3") @PathVariable Long id) {
        return usuarioService.obtener(id)
                .map(assembler::toModel)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @Operation(summary = "Resumen de un usuario", description = "Datos minimos (id, nombre y rol) que usan los otros microservicios para validar propietarios y veterinarios. Disponible para el personal y para llamadas internas con rol SERVICIO.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Resumen del usuario"),
            @ApiResponse(responseCode = "401", description = "Falta el token JWT o no es valido", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":401,\"error\":\"Autenticacion requerida\"}"))),
            @ApiResponse(responseCode = "403", description = "Solo personal o microservicios", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":403,\"error\":\"Acceso denegado\"}"))),
            @ApiResponse(responseCode = "404", description = "El usuario no existe", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":404,\"error\":\"Usuario no encontrado\"}")))
    })
    @PreAuthorize("hasAnyRole('SERVICIO', 'EMPLEADO', 'GERENTE')")
    @GetMapping("/{id}/resumen")
    public ResponseEntity<UsuarioResumen> resumen(@Parameter(description = "ID del usuario", example = "2") @PathVariable Long id) {
        return usuarioService.obtener(id)
                .map(u -> new UsuarioResumen(u.getId(), u.getNombre(), u.getApellido(), u.getRol()))
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @Operation(summary = "Actualizar un perfil", description = "Actualiza nombre, apellido, telefono y direccion. No permite cambiar correo, clave ni rol.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Perfil actualizado"),
            @ApiResponse(responseCode = "400", description = "Datos de entrada invalidos", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":400,\"error\":\"Los datos enviados no son validos\"}"))),
            @ApiResponse(responseCode = "401", description = "Falta el token JWT o no es valido", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":401,\"error\":\"Autenticacion requerida\"}"))),
            @ApiResponse(responseCode = "403", description = "Un cliente solo puede editar su propio perfil", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":403,\"error\":\"Acceso denegado\"}"))),
            @ApiResponse(responseCode = "404", description = "El usuario no existe", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":404,\"error\":\"Usuario no encontrado\"}")))
    })
    @io.swagger.v3.oas.annotations.parameters.RequestBody(description = "Datos editables", required = true,
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = UsuarioActualizacionRequest.class),
                    examples = @ExampleObject(name = "Perfil", value = "{\"nombre\":\"Ana\",\"apellido\":\"Perez\",\"telefono\":\"+56912345678\",\"direccion\":\"Av. Providencia 1234, Santiago\"}")))
    @PreAuthorize("hasRole('GERENTE') or @acceso.esUsuario(authentication, #id)")
    @PutMapping("/{id}")
    public ResponseEntity<EntityModel<Usuario>> actualizar(
            @Parameter(description = "ID del usuario", example = "3") @PathVariable Long id,
            @Valid @RequestBody UsuarioActualizacionRequest datos) {
        return ResponseEntity.ok(assembler.toModel(usuarioService.actualizar(id, datos)));
    }

    @Operation(summary = "Cambiar el rol de un usuario", description = "Asigna CLIENTE, EMPLEADO o GERENTE. Solo GERENTE. El nuevo rol aplica desde el siguiente inicio de sesion.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Rol actualizado"),
            @ApiResponse(responseCode = "400", description = "Rol invalido", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":400,\"error\":\"Los datos enviados no son validos\"}"))),
            @ApiResponse(responseCode = "401", description = "Falta el token JWT o no es valido", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":401,\"error\":\"Autenticacion requerida\"}"))),
            @ApiResponse(responseCode = "403", description = "Solo GERENTE", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":403,\"error\":\"Acceso denegado\"}"))),
            @ApiResponse(responseCode = "404", description = "El usuario no existe", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":404,\"error\":\"Usuario no encontrado\"}")))
    })
    @io.swagger.v3.oas.annotations.parameters.RequestBody(description = "Nuevo rol", required = true,
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = CambioRolRequest.class),
                    examples = @ExampleObject(name = "Empleado", value = "{\"rol\":\"EMPLEADO\"}")))
    @PreAuthorize("hasRole('GERENTE')")
    @PutMapping("/{id}/rol")
    public ResponseEntity<EntityModel<Usuario>> cambiarRol(
            @Parameter(description = "ID del usuario", example = "3") @PathVariable Long id,
            @Valid @RequestBody CambioRolRequest datos) {
        return ResponseEntity.ok(assembler.toModel(usuarioService.cambiarRol(id, datos.rol())));
    }

    @Operation(summary = "Eliminar una cuenta", description = "Elimina la cuenta y sus datos personales. El titular puede eliminar su propia cuenta (derecho de supresion, Ley 21.719); el GERENTE puede eliminar cualquiera.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Usuario eliminado", content = @Content),
            @ApiResponse(responseCode = "401", description = "Falta el token JWT o no es valido", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":401,\"error\":\"Autenticacion requerida\"}"))),
            @ApiResponse(responseCode = "403", description = "Solo el titular de la cuenta o el GERENTE", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":403,\"error\":\"Acceso denegado\"}"))),
            @ApiResponse(responseCode = "404", description = "El usuario no existe", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":404,\"error\":\"Usuario no encontrado\"}")))
    })
    @PreAuthorize("hasRole('GERENTE') or @acceso.esUsuario(authentication, #id)")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@Parameter(description = "ID del usuario", example = "3") @PathVariable Long id) {
        usuarioService.eliminar(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Listar usuarios", description = "Todos los usuarios de la plataforma. Solo GERENTE.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Coleccion de usuarios"),
            @ApiResponse(responseCode = "401", description = "Falta el token JWT o no es valido", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":401,\"error\":\"Autenticacion requerida\"}"))),
            @ApiResponse(responseCode = "403", description = "Solo GERENTE", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":403,\"error\":\"Acceso denegado\"}")))
    })
    @PreAuthorize("hasRole('GERENTE')")
    @GetMapping
    public ResponseEntity<CollectionModel<EntityModel<Usuario>>> listar() {
        CollectionModel<EntityModel<Usuario>> modelo = assembler.toCollectionModel(usuarioService.listar());
        modelo.add(linkTo(methodOn(UsuarioController.class).listar()).withSelfRel());
        return ResponseEntity.ok(modelo);
    }
}
