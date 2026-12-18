package com.petsalud.usuarios.controller;

import com.petsalud.common.security.JwtUtil;
import com.petsalud.common.security.MonitorSeguridad;
import com.petsalud.common.web.ErrorRespuesta;
import com.petsalud.usuarios.dto.LoginRequest;
import com.petsalud.usuarios.dto.LoginResponse;
import com.petsalud.usuarios.entity.Usuario;
import com.petsalud.usuarios.service.UsuarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Autenticacion", description = "Inicio de sesion y emision de tokens JWT")
public class AuthController {

    private final UsuarioService usuarioService;
    private final JwtUtil jwtUtil;
    private final MonitorSeguridad monitor;

    public AuthController(UsuarioService usuarioService, JwtUtil jwtUtil, MonitorSeguridad monitor) {
        this.usuarioService = usuarioService;
        this.jwtUtil = jwtUtil;
        this.monitor = monitor;
    }

    @Operation(summary = "Iniciar sesion", description = "Valida las credenciales y entrega un JWT con vigencia de una hora, que incluye el id y el rol del usuario. Responde el mismo mensaje si el correo no existe o la clave es incorrecta.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Credenciales validas", content = @Content(mediaType = "application/json", schema = @Schema(implementation = LoginResponse.class))),
            @ApiResponse(responseCode = "400", description = "Formato de la solicitud invalido", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":400,\"error\":\"El formato de la solicitud no es valido\"}"))),
            @ApiResponse(responseCode = "401", description = "Credenciales invalidas", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorRespuesta.class), examples = @ExampleObject(value = "{\"estado\":401,\"error\":\"Credenciales invalidas\"}")))
    })
    @io.swagger.v3.oas.annotations.parameters.RequestBody(description = "Credenciales del usuario", required = true,
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = LoginRequest.class),
                    examples = @ExampleObject(name = "Gerente", value = "{\"email\":\"gerente@petsalud.cl\",\"password\":\"Gerente2026x\"}")))
    @SecurityRequirements
    @PostMapping("/login")
    public ResponseEntity<?> login(@Valid @RequestBody LoginRequest datos, HttpServletRequest request) {
        Optional<Usuario> usuario = usuarioService.autenticar(datos.email(), datos.password());
        if (usuario.isEmpty()) {
            monitor.loginFallido(datos.email(), request);
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(new ErrorRespuesta(401, "Credenciales invalidas"));
        }
        Usuario u = usuario.get();
        monitor.loginExitoso(u.getEmail(), request);
        String token = jwtUtil.generarToken(u.getId(), u.getEmail(), u.getRol().name());
        return ResponseEntity.ok(new LoginResponse(token, "Bearer", jwtUtil.getExpiracionSegundos(), u.getRol().name(), u.getId()));
    }
}
