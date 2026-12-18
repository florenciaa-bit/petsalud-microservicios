package com.petsalud.usuarios;

import com.jayway.jsonpath.JsonPath;
import com.petsalud.common.security.JwtUtil;
import com.petsalud.usuarios.entity.Rol;
import com.petsalud.usuarios.entity.Usuario;
import com.petsalud.usuarios.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Pruebas de integracion del microservicio de usuarios: seguridad, HATEOAS y contrato OpenAPI. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class UsuariosIntegracionTest {

    private static final String HASH = new BCryptPasswordEncoder(4).encode("Clave2026x");

    @Autowired private MockMvc mvc;
    @Autowired private UsuarioRepository usuarios;
    @Autowired private JwtUtil jwtUtil;
    @Autowired @Qualifier("requestMappingHandlerMapping") private RequestMappingHandlerMapping mapeos;

    private Usuario clienteA;
    private Usuario clienteB;
    private Usuario empleado;
    private Usuario gerente;

    @BeforeEach
    void preparar() {
        clienteA = crear("a@test.cl", Rol.CLIENTE);
        clienteB = crear("b@test.cl", Rol.CLIENTE);
        empleado = crear("vet@test.cl", Rol.EMPLEADO);
        gerente = crear("gerente@test.cl", Rol.GERENTE);
    }

    private Usuario crear(String email, Rol rol) {
        return usuarios.save(Usuario.builder().email(email).password(HASH).nombre("N").apellido("A").rol(rol).build());
    }

    private MockHttpServletRequestBuilder como(Usuario u, MockHttpServletRequestBuilder p) {
        return p.header(HttpHeaders.AUTHORIZATION, "Bearer " + jwtUtil.generarToken(u.getId(), u.getEmail(), u.getRol().name()));
    }

    private MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder p, String cuerpo) {
        return p.contentType(MediaType.APPLICATION_JSON).content(cuerpo);
    }

    // ---------- Autenticacion ----------

    @Test
    @DisplayName("AUT-01 login correcto entrega un JWT con el id y el rol")
    void login() throws Exception {
        String r = mvc.perform(json(post("/api/auth/login"), "{\"email\":\"a@test.cl\",\"password\":\"Clave2026x\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tipo").value("Bearer"))
                .andExpect(jsonPath("$.rol").value("CLIENTE"))
                .andReturn().getResponse().getContentAsString();
        var usuario = jwtUtil.validarToken(JsonPath.read(r, "$.token"));
        assertThat(usuario.id()).isEqualTo(clienteA.getId());
        assertThat(usuario.rol()).isEqualTo("CLIENTE");
    }

    @Test
    @DisplayName("AUT-02 clave incorrecta y correo inexistente responden lo mismo")
    void loginIncorrecto() throws Exception {
        mvc.perform(json(post("/api/auth/login"), "{\"email\":\"a@test.cl\",\"password\":\"mala\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("Credenciales invalidas"));
        mvc.perform(json(post("/api/auth/login"), "{\"email\":\"nadie@test.cl\",\"password\":\"mala\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("Credenciales invalidas"));
    }

    @Test
    @DisplayName("AUT-03 inyeccion SQL en el login no autentica")
    void loginInyeccion() throws Exception {
        mvc.perform(json(post("/api/auth/login"), "{\"email\":\"' OR '1'='1' -- \",\"password\":\"x\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("AUT-04 sin token, token alterado o HTTP Basic responden 401")
    void sinCredenciales() throws Exception {
        mvc.perform(get("/api/usuarios")).andExpect(status().isUnauthorized());
        String t = jwtUtil.generarToken(gerente.getId(), gerente.getEmail(), "GERENTE");
        mvc.perform(get("/api/usuarios").header(HttpHeaders.AUTHORIZATION, "Bearer " + t.substring(0, t.length() - 2) + "xx"))
                .andExpect(status().isUnauthorized());
        String basic = Base64.getEncoder().encodeToString("gerente@test.cl:Clave2026x".getBytes(StandardCharsets.UTF_8));
        mvc.perform(get("/api/usuarios").header(HttpHeaders.AUTHORIZATION, "Basic " + basic))
                .andExpect(status().isUnauthorized());
    }

    // ---------- Registro ----------

    @Test
    @DisplayName("REG-01 registro responde 201, ignora el rol enviado y no devuelve la clave")
    void registro() throws Exception {
        mvc.perform(json(post("/api/usuarios/registro"),
                        "{\"email\":\"nuevo@test.cl\",\"password\":\"Clave2026x\",\"nombre\":\"Ana\",\"apellido\":\"Perez\",\"rol\":\"GERENTE\"}"))
                .andExpect(status().isCreated())
                .andExpect(header().string(HttpHeaders.LOCATION, containsString("/api/usuarios/")))
                .andExpect(jsonPath("$.rol").value("CLIENTE"))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$._links.login.href").value(endsWith("/api/auth/login")));
        assertThat(usuarios.findByEmail("nuevo@test.cl").orElseThrow().getPassword()).startsWith("$2a$12$");
    }

    @Test
    @DisplayName("REG-02 registro rechaza HTML en el nombre (XSS)")
    void registroXss() throws Exception {
        mvc.perform(json(post("/api/usuarios/registro"),
                        "{\"email\":\"x@test.cl\",\"password\":\"Clave2026x\",\"nombre\":\"<script>alert(1)</script>\",\"apellido\":\"P\"}"))
                .andExpect(status().isBadRequest());
    }

    // ---------- Roles y propiedad ----------

    @Test
    @DisplayName("ROL-01 solo el gerente lista usuarios")
    void listar() throws Exception {
        mvc.perform(como(clienteA, get("/api/usuarios"))).andExpect(status().isForbidden());
        mvc.perform(como(empleado, get("/api/usuarios"))).andExpect(status().isForbidden());
        mvc.perform(como(gerente, get("/api/usuarios")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._embedded.usuarios.length()").value(4));
    }

    @Test
    @DisplayName("ROL-02 un cliente ve su perfil pero no el de otro")
    void propiedad() throws Exception {
        mvc.perform(como(clienteA, get("/api/usuarios/" + clienteA.getId()))).andExpect(status().isOk());
        mvc.perform(como(clienteB, get("/api/usuarios/" + clienteA.getId()))).andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("ROL-05 el titular puede eliminar su cuenta (derecho de supresion) pero no la de otro")
    void eliminarCuenta() throws Exception {
        mvc.perform(como(clienteB, delete("/api/usuarios/" + clienteA.getId()))).andExpect(status().isForbidden());
        mvc.perform(como(clienteA, delete("/api/usuarios/" + clienteA.getId()))).andExpect(status().isNoContent());
        assertThat(usuarios.findById(clienteA.getId())).isEmpty();
    }

    @Test
    @DisplayName("ROL-03 el resumen interno acepta el token de servicio y rechaza al cliente")
    void resumenInterno() throws Exception {
        mvc.perform(get("/api/usuarios/" + empleado.getId() + "/resumen")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + jwtUtil.generarTokenServicio("ms-clinica")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rol").value("EMPLEADO"));
        mvc.perform(como(clienteA, get("/api/usuarios/" + empleado.getId() + "/resumen"))).andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("ROL-04 todo endpoint, salvo login y registro, declara @PreAuthorize")
    void todosProtegidos() {
        Set<String> publicos = Set.of("login", "registrar");
        List<String> sinProteger = mapeos.getHandlerMethods().values().stream()
                .filter(h -> h.getBeanType().getPackageName().startsWith("com.petsalud"))
                .filter(h -> !publicos.contains(h.getMethod().getName()))
                .filter(h -> !h.hasMethodAnnotation(org.springframework.security.access.prepost.PreAuthorize.class))
                .map(h -> h.getMethod().getName())
                .toList();
        assertThat(sinProteger).isEmpty();
    }

    // ---------- HATEOAS ----------

    @Test
    @DisplayName("HAT-01 el perfil enlaza a recursos de los otros microservicios a traves del gateway")
    void enlacesGateway() throws Exception {
        mvc.perform(como(clienteA, get("/api/usuarios/" + clienteA.getId()))
                        .header("X-Forwarded-Host", "localhost:8080")
                        .header("X-Forwarded-Proto", "http"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$._links.self.href").value("http://localhost:8080/api/usuarios/" + clienteA.getId()))
                .andExpect(jsonPath("$._links.mascotas.href").value("http://localhost:8080/api/mascotas/propietario/" + clienteA.getId()))
                .andExpect(jsonPath("$._links.ventas.href").value(endsWith("/api/ventas/usuario/" + clienteA.getId())))
                .andExpect(jsonPath("$._links['cambiar-rol']").doesNotExist());
    }

    @Test
    @DisplayName("HAT-02 el gerente recibe ademas los enlaces de administracion")
    void enlacesGerente() throws Exception {
        mvc.perform(como(gerente, get("/api/usuarios/" + clienteA.getId())))
                .andExpect(jsonPath("$._links['cambiar-rol'].href").value(endsWith("/rol")))
                .andExpect(jsonPath("$._links.usuarios.href").value(endsWith("/api/usuarios")));
    }

    // ---------- OpenAPI ----------

    @Test
    @DisplayName("OAS-01 contrato publico, con esquema JWT y servidor del gateway")
    void contrato() throws Exception {
        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.openapi").value(startsWith("3.")))
                .andExpect(jsonPath("$.servers[0].url").value("http://localhost:8080"))
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.bearerFormat").value("JWT"));
    }

    @Test
    @DisplayName("OAS-02 todos los endpoints documentados; login y registro sin token")
    void todosDocumentados() throws Exception {
        String doc = mvc.perform(get("/v3/api-docs")).andReturn().getResponse().getContentAsString();
        Map<String, Map<String, Map<String, Object>>> rutas = JsonPath.read(doc, "$.paths");
        long operaciones = rutas.values().stream().mapToLong(Map::size).sum();
        long endpoints = mapeos.getHandlerMethods().values().stream()
                .filter(h -> h.getBeanType().getPackageName().startsWith("com.petsalud")).count();
        assertThat(operaciones).isEqualTo(endpoints);
        rutas.forEach((ruta, metodos) -> metodos.forEach((metodo, op) -> {
            assertThat((String) op.get("summary")).as(metodo + " " + ruta).isNotBlank();
            assertThat(op.get("description")).as(metodo + " " + ruta).isNotNull();
        }));
        List<Object> login = JsonPath.read(doc, "$.paths['/api/auth/login'].post.security");
        assertThat(login).isEmpty();
    }
}
