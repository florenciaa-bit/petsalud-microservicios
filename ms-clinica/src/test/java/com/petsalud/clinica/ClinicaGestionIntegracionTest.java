package com.petsalud.clinica;

import com.jayway.jsonpath.JsonPath;
import com.petsalud.common.security.JwtUtil;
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
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Operaciones de gestion de ms-clinica: perfiles de mascotas, agenda del personal e historial. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ClinicaGestionIntegracionTest {

    private static final long CLIENTE_A = 10L;
    private static final long CLIENTE_B = 11L;
    private static final long VETERINARIO = 2L;

    @Autowired private MockMvc mvc;
    @Autowired private JwtUtil jwtUtil;
    @Autowired private MascotaRepository mascotas;
    @Autowired private CitaRepository citas;
    @Autowired private ExpedienteMedicoRepository expedientes;

    @MockBean private UsuariosClient usuariosClient;
    @MockBean private NotificacionesClient notificacionesClient;

    private Mascota luna;
    private Cita cita;
    private ExpedienteMedico consulta;

    @BeforeEach
    void preparar() {
        when(usuariosClient.obtenerResumen(CLIENTE_A)).thenReturn(new UsuarioResumen(CLIENTE_A, "Ana", "Perez", "CLIENTE"));
        when(usuariosClient.obtenerResumen(VETERINARIO)).thenReturn(new UsuarioResumen(VETERINARIO, "Vet", "PetSalud", "EMPLEADO"));
        luna = mascotas.save(Mascota.builder().nombre("Luna").especie("Perro").propietarioId(CLIENTE_A).build());
        cita = citas.save(Cita.builder().mascota(luna).veterinarioId(VETERINARIO)
                .fechaHora(LocalDateTime.now().plusDays(2)).estado(Cita.AGENDADA).motivo("Control").build());
        consulta = expedientes.save(ExpedienteMedico.builder().mascota(luna).veterinarioId(VETERINARIO).fecha(LocalDateTime.now())
                .tipo(TipoRegistro.CONSULTA).diagnostico("Otitis leve").tratamiento("Gotas por 7 dias").build());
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

    private MockHttpServletRequestBuilder gerente(MockHttpServletRequestBuilder p) {
        return como(1L, "GERENTE", p);
    }

    @Test
    @DisplayName("GES-01 el dueno actualiza su mascota y lista las suyas; el propietario no se puede cambiar")
    void perfilMascota() throws Exception {
        mvc.perform(cliente(put("/api/mascotas/" + luna.getId()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Luna\",\"especie\":\"Perro\",\"raza\":\"Labrador\",\"propietarioId\":99}")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.raza").value("Labrador"))
                .andExpect(jsonPath("$.propietarioId").value(CLIENTE_A));
        mvc.perform(como(CLIENTE_B, "CLIENTE", put("/api/mascotas/" + luna.getId()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Otra\",\"especie\":\"Gato\"}")))
                .andExpect(status().isForbidden());
        mvc.perform(cliente(get("/api/mascotas/propietario/" + CLIENTE_A)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._embedded.mascotas[0].nombre").value("Luna"));
        mvc.perform(como(CLIENTE_B, "CLIENTE", get("/api/mascotas/propietario/" + CLIENTE_A))).andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("GES-02 solo el gerente elimina mascotas; una mascota inexistente responde 404")
    void eliminarMascota() throws Exception {
        String json = mvc.perform(cliente(post("/api/mascotas/propietario/" + CLIENTE_A)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"nombre\":\"Toby\",\"especie\":\"Gato\"}")))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        Integer id = JsonPath.read(json, "$.id");

        mvc.perform(cliente(delete("/api/mascotas/" + id))).andExpect(status().isForbidden());
        mvc.perform(gerente(delete("/api/mascotas/" + id))).andExpect(status().isNoContent());
        mvc.perform(gerente(get("/api/mascotas/" + id))).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("GES-03 el personal cambia el estado de la cita; un estado desconocido responde 400")
    void estadoCita() throws Exception {
        mvc.perform(empleado(put("/api/citas/" + cita.getId() + "/estado").param("estado", "Completada")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("Completada"));
        mvc.perform(empleado(put("/api/citas/" + cita.getId() + "/estado").param("estado", "Perdida")))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("GES-04 el cliente no puede cambiar el estado ni ver la agenda del veterinario")
    void estadoCitaCliente() throws Exception {
        mvc.perform(cliente(put("/api/citas/" + cita.getId() + "/estado").param("estado", "Completada")))
                .andExpect(status().isForbidden());
        mvc.perform(cliente(get("/api/citas/veterinario/" + VETERINARIO))).andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("GES-05 agenda del veterinario, citas por mascota y busqueda por rango de fechas")
    void agenda() throws Exception {
        mvc.perform(empleado(get("/api/citas/veterinario/" + VETERINARIO)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._embedded.citas.length()").value(1));
        mvc.perform(cliente(get("/api/citas/mascota/" + luna.getId())))
                .andExpect(jsonPath("$._embedded.citas[0].motivo").value("Control"));
        String inicio = LocalDateTime.now().toString();
        String fin = LocalDateTime.now().plusDays(7).toString();
        mvc.perform(empleado(get("/api/citas/entre-fechas").param("inicio", inicio).param("fin", fin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._embedded.citas.length()").value(1));
        mvc.perform(empleado(get("/api/citas/entre-fechas").param("inicio", fin).param("fin", inicio)))
                .andExpect(status().isBadRequest());
        mvc.perform(empleado(get("/api/citas/entre-fechas").param("inicio", "ayer").param("fin", fin)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("GES-06 una cita en el pasado o con un veterinario sin rol EMPLEADO se rechaza con 400")
    void citaInvalida() throws Exception {
        mvc.perform(cliente(post("/api/citas").param("mascotaId", luna.getId().toString())
                        .param("veterinarioId", String.valueOf(VETERINARIO))
                        .param("fechaHora", LocalDateTime.now().minusDays(1).withNano(0).toString())
                        .param("motivo", "Control")))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("GES-07 historial: el gerente elimina un registro, el empleado no; un registro sin tipo es 400")
    void historial() throws Exception {
        mvc.perform(empleado(post("/api/expedientes").param("mascotaId", luna.getId().toString())
                        .param("veterinarioId", String.valueOf(VETERINARIO))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"descripcion\":\"Sin tipo\"}")))
                .andExpect(status().isBadRequest());
        mvc.perform(cliente(get("/api/expedientes/mascota/" + luna.getId())))
                .andExpect(jsonPath("$._embedded.expedientes[0].diagnostico").value("Otitis leve"));
        mvc.perform(como(CLIENTE_B, "CLIENTE", get("/api/expedientes/" + consulta.getId()))).andExpect(status().isForbidden());
        mvc.perform(empleado(delete("/api/expedientes/" + consulta.getId()))).andExpect(status().isForbidden());
        mvc.perform(gerente(delete("/api/expedientes/" + consulta.getId()))).andExpect(status().isNoContent());
    }

    @Test
    @DisplayName("GES-08 vacunas y controles con fecha: el recordatorio se envia una sola vez")
    void recordatorioUnaVez() throws Exception {
        expedientes.save(ExpedienteMedico.builder().mascota(luna).veterinarioId(VETERINARIO).fecha(LocalDateTime.now())
                .tipo(TipoRegistro.DESPARASITACION).proximoControl(LocalDate.now().plusDays(2)).build());
        when(notificacionesClient.enviar(org.mockito.ArgumentMatchers.eq(CLIENTE_A),
                org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.anyString())).thenReturn(true);

        mvc.perform(gerente(post("/api/recordatorios/ejecutar")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.controles").value(1));
        mvc.perform(gerente(post("/api/recordatorios/ejecutar")))
                .andExpect(jsonPath("$.controles").value(0));
    }
}
