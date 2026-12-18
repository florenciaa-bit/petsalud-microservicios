package com.petsalud.clinica;

import com.jayway.jsonpath.JsonPath;
import com.petsalud.common.security.JwtUtil;
import com.petsalud.common.web.ServicioNoDisponibleException;
import com.petsalud.clinica.cliente.NotificacionesClient;
import com.petsalud.clinica.cliente.UsuariosClient;
import com.petsalud.clinica.dto.UsuarioResumen;
import com.petsalud.clinica.entity.Cita;
import com.petsalud.clinica.entity.ExpedienteMedico;
import com.petsalud.clinica.entity.Mascota;
import com.petsalud.clinica.entity.TipoRegistro;
import com.petsalud.clinica.repository.CitaRepository;
import com.petsalud.clinica.repository.ExpedienteMedicoRepository;
import com.petsalud.clinica.repository.MascotaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.endsWith;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Pruebas de integracion de ms-clinica. Los otros microservicios se simulan con @MockBean,
 * asi la prueba verifica este servicio de forma aislada.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ClinicaIntegracionTest {

    private static final long CLIENTE_A = 10L;
    private static final long CLIENTE_B = 11L;
    private static final long VETERINARIO = 2L;
    private static final long GERENTE = 1L;

    @Autowired private MockMvc mvc;
    @Autowired private JwtUtil jwtUtil;
    @Autowired private MascotaRepository mascotas;
    @Autowired private CitaRepository citas;
    @Autowired private ExpedienteMedicoRepository expedientes;
    @Autowired @Qualifier("requestMappingHandlerMapping") private RequestMappingHandlerMapping mapeos;

    @MockBean private UsuariosClient usuariosClient;
    @MockBean private NotificacionesClient notificacionesClient;

    private Mascota luna;
    private Cita cita;
    private ExpedienteMedico vacuna;
    private final String manana = LocalDateTime.now().plusDays(1).withHour(10).withMinute(0).withSecond(0).withNano(0).toString();

    @BeforeEach
    void preparar() {
        when(usuariosClient.obtenerResumen(CLIENTE_A)).thenReturn(new UsuarioResumen(CLIENTE_A, "Ana", "Perez", "CLIENTE"));
        when(usuariosClient.obtenerResumen(VETERINARIO)).thenReturn(new UsuarioResumen(VETERINARIO, "Vet", "PetSalud", "EMPLEADO"));
        luna = mascotas.save(Mascota.builder().nombre("Luna").especie("Perro").propietarioId(CLIENTE_A).build());
        cita = citas.save(Cita.builder().mascota(luna).veterinarioId(VETERINARIO)
                .fechaHora(LocalDateTime.now().plusDays(3)).estado(Cita.AGENDADA).motivo("Control").build());
        vacuna = expedientes.save(ExpedienteMedico.builder().mascota(luna).veterinarioId(VETERINARIO).fecha(LocalDateTime.now())
                .tipo(TipoRegistro.VACUNA).descripcion("Antirrabica").proximoControl(LocalDate.now().plusDays(1)).build());
    }

    private MockHttpServletRequestBuilder como(long id, String rol, MockHttpServletRequestBuilder p) {
        return p.header(HttpHeaders.AUTHORIZATION, "Bearer " + jwtUtil.generarToken(id, "u" + id + "@test.cl", rol));
    }

    private MockHttpServletRequestBuilder cliente(MockHttpServletRequestBuilder p) {
        return como(CLIENTE_A, "CLIENTE", p);
    }

    private MockHttpServletRequestBuilder empleado(MockHttpServletRequestBuilder p) {
        return como(VETERINARIO, "EMPLEADO", p);
    }

    private MockHttpServletRequestBuilder agendar(String fecha) {
        return post("/api/citas").param("mascotaId", luna.getId().toString())
                .param("veterinarioId", String.valueOf(VETERINARIO)).param("fechaHora", fecha).param("motivo", "Vacuna");
    }

    // ---------- Mascotas ----------

    @Test
    @DisplayName("MAS-01 el cliente registra su mascota: 201, Location y enlace al propietario en ms-usuarios")
    void registrarMascota() throws Exception {
        mvc.perform(cliente(post("/api/mascotas/propietario/" + CLIENTE_A)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"nombre\":\"Toby\",\"especie\":\"Gato\"}")))
                .andExpect(status().isCreated())
                .andExpect(header().string(HttpHeaders.LOCATION, containsString("/api/mascotas/")))
                .andExpect(jsonPath("$.propietarioId").value(CLIENTE_A))
                .andExpect(jsonPath("$._links.propietario.href").value(endsWith("/api/usuarios/" + CLIENTE_A)))
                .andExpect(jsonPath("$._links['agendar-cita'].href").value(containsString("mascotaId=")));
    }

    @Test
    @DisplayName("MAS-02 un cliente no registra mascotas a nombre de otro, ni ve mascotas ajenas")
    void mascotaAjena() throws Exception {
        mvc.perform(como(CLIENTE_B, "CLIENTE", post("/api/mascotas/propietario/" + CLIENTE_A)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"nombre\":\"Toby\",\"especie\":\"Gato\"}")))
                .andExpect(status().isForbidden());
        mvc.perform(como(CLIENTE_B, "CLIENTE", get("/api/mascotas/" + luna.getId()))).andExpect(status().isForbidden());
        mvc.perform(cliente(get("/api/mascotas/" + luna.getId()))).andExpect(status().isOk());
    }

    @Test
    @DisplayName("MAS-03 rechaza HTML en los datos de la mascota (XSS)")
    void mascotaXss() throws Exception {
        mvc.perform(cliente(post("/api/mascotas/propietario/" + CLIENTE_A)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"nombre\":\"<img src=x onerror=alert(1)>\",\"especie\":\"Gato\"}")))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("MAS-04 si ms-usuarios no responde, el registro devuelve 503")
    void servicioCaido() throws Exception {
        when(usuariosClient.obtenerResumen(CLIENTE_A)).thenThrow(new ServicioNoDisponibleException("El servicio de usuarios no esta disponible"));
        mvc.perform(cliente(post("/api/mascotas/propietario/" + CLIENTE_A)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"nombre\":\"Toby\",\"especie\":\"Gato\"}")))
                .andExpect(status().isServiceUnavailable());
    }

    // ---------- Citas ----------

    @Test
    @DisplayName("CIT-01 agendar responde 201 con enlaces; el mismo horario despues responde 409")
    void agendarYConflicto() throws Exception {
        mvc.perform(cliente(agendar(manana)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estado").value("Agendada"))
                .andExpect(jsonPath("$._links.mascota.href").exists())
                .andExpect(jsonPath("$._links.cancelar.href").exists());
        mvc.perform(cliente(agendar(manana)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("El veterinario ya tiene una cita en ese horario"));
    }

    @Test
    @DisplayName("CIT-02 la misma cita entrega enlaces distintos al cliente y al empleado")
    void enlacesPorRol() throws Exception {
        mvc.perform(cliente(get("/api/citas/" + cita.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._links.expedientes.href").exists())
                .andExpect(jsonPath("$._links['actualizar-estado']").doesNotExist());
        mvc.perform(empleado(get("/api/citas/" + cita.getId())))
                .andExpect(jsonPath("$._links['actualizar-estado'].templated").value(true))
                .andExpect(jsonPath("$._links['agenda-veterinario'].href").exists())
                .andExpect(jsonPath("$._links.veterinario.href").value(endsWith("/api/usuarios/" + VETERINARIO)));
        mvc.perform(como(CLIENTE_B, "CLIENTE", get("/api/citas/" + cita.getId()))).andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("CIT-03 GET /api/citas lista todas solo para el personal")
    void listarCitas() throws Exception {
        mvc.perform(empleado(get("/api/citas")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._embedded.citas[0]._links.self.href").exists());
        mvc.perform(cliente(get("/api/citas"))).andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("CIT-04 cancelar conserva la cita y quita el enlace cancelar")
    void cancelar() throws Exception {
        mvc.perform(cliente(put("/api/citas/" + cita.getId() + "/cancelar")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("Cancelada"))
                .andExpect(jsonPath("$._links.cancelar").doesNotExist());
    }

    // ---------- Expedientes ----------

    @Test
    @DisplayName("EXP-01 solo el personal agrega registros clinicos")
    void agregarExpediente() throws Exception {
        String ruta = "/api/expedientes?mascotaId=" + luna.getId() + "&veterinarioId=" + VETERINARIO;
        String cuerpo = "{\"tipo\":\"VACUNA\",\"descripcion\":\"Antirrabica\",\"proximoControl\":\"2027-12-20\"}";
        mvc.perform(cliente(post(ruta).contentType(MediaType.APPLICATION_JSON).content(cuerpo))).andExpect(status().isForbidden());
        mvc.perform(empleado(post(ruta).contentType(MediaType.APPLICATION_JSON).content(cuerpo)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.veterinarioId").value(VETERINARIO))
                .andExpect(jsonPath("$._links['historial-mascota'].href").exists());
    }

    @Test
    @DisplayName("EXP-02 el dueno ve su historial; eliminar solo aparece para el gerente")
    void expedienteEnlaces() throws Exception {
        mvc.perform(cliente(get("/api/expedientes/" + vacuna.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._links.mascota.href").exists())
                .andExpect(jsonPath("$._links.eliminar").doesNotExist());
        mvc.perform(como(GERENTE, "GERENTE", get("/api/expedientes/" + vacuna.getId())))
                .andExpect(jsonPath("$._links.eliminar.href").exists());
        mvc.perform(empleado(get("/api/expedientes")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._embedded.expedientes.length()").value(1));
    }

    // ---------- Recordatorios ----------

    @Test
    @DisplayName("REC-01 el gerente ejecuta los recordatorios: la vacuna de manana se notifica")
    void recordatorios() throws Exception {
        when(notificacionesClient.enviar(eq(CLIENTE_A), anyString(), anyString())).thenReturn(true);
        mvc.perform(como(GERENTE, "GERENTE", post("/api/recordatorios/ejecutar")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.controles").value(1))
                .andExpect(jsonPath("$.fallidos").value(0));
        mvc.perform(cliente(post("/api/recordatorios/ejecutar"))).andExpect(status().isForbidden());
    }

    // ---------- Seguridad y contrato ----------

    @Test
    @DisplayName("SEG-01 sin token responde 401 y todo endpoint declara @PreAuthorize")
    void seguridad() throws Exception {
        mvc.perform(get("/api/citas/" + cita.getId())).andExpect(status().isUnauthorized());
        List<String> sinProteger = mapeos.getHandlerMethods().values().stream()
                .filter(h -> h.getBeanType().getPackageName().startsWith("com.petsalud"))
                .filter(h -> !h.hasMethodAnnotation(PreAuthorize.class))
                .map(h -> h.getMethod().getName()).toList();
        assertThat(sinProteger).isEmpty();
    }

    @Test
    @DisplayName("OAS-01 contrato publico con todos los endpoints documentados")
    void contrato() throws Exception {
        String doc = mvc.perform(get("/v3/api-docs")).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        Map<String, Map<String, Map<String, Object>>> rutas = JsonPath.read(doc, "$.paths");
        long operaciones = rutas.values().stream().mapToLong(Map::size).sum();
        long endpoints = mapeos.getHandlerMethods().values().stream()
                .filter(h -> h.getBeanType().getPackageName().startsWith("com.petsalud")).count();
        assertThat(operaciones).isEqualTo(endpoints);
        rutas.forEach((ruta, metodos) -> metodos.forEach((metodo, op) -> {
            assertThat((String) op.get("summary")).as(metodo + " " + ruta).isNotBlank();
            assertThat(((Map<?, ?>) op.get("responses")).containsKey("401")).as(metodo + " " + ruta).isTrue();
        }));
        assertThat(rutas).containsKeys("/api/citas", "/api/expedientes", "/api/recordatorios/ejecutar");
    }
}
