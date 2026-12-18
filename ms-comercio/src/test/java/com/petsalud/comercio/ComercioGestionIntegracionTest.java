package com.petsalud.comercio;

import com.jayway.jsonpath.JsonPath;
import com.petsalud.common.security.JwtUtil;
import com.petsalud.comercio.entity.Producto;
import com.petsalud.comercio.repository.PedidoProveedorRepository;
import com.petsalud.comercio.repository.ProductoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Operaciones de gestion de ms-comercio: catalogo, ventas, puntos y bandeja de notificaciones. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ComercioGestionIntegracionTest {

    private static final long CLIENTE_A = 10L;
    private static final long CLIENTE_B = 11L;

    @Autowired private MockMvc mvc;
    @Autowired private JwtUtil jwtUtil;
    @Autowired private ProductoRepository productos;
    @Autowired private PedidoProveedorRepository pedidos;

    private Producto alimento;

    @BeforeEach
    void preparar() {
        alimento = productos.save(Producto.builder().nombre("Royal Canin 3 kg").precio(new BigDecimal("15990"))
                .stock(20).umbralStock(5).categoria("Alimentos").sucursal("Providencia").build());
    }

    private MockHttpServletRequestBuilder como(long id, String rol, MockHttpServletRequestBuilder p) {
        return p.header(HttpHeaders.AUTHORIZATION, "Bearer " + jwtUtil.generarToken(id, "u" + id + "@test.cl", rol));
    }

    private MockHttpServletRequestBuilder cliente(MockHttpServletRequestBuilder p) {
        return como(CLIENTE_A, "CLIENTE", p);
    }

    private MockHttpServletRequestBuilder empleado(MockHttpServletRequestBuilder p) {
        return como(2L, "EMPLEADO", p);
    }

    private MockHttpServletRequestBuilder gerente(MockHttpServletRequestBuilder p) {
        return como(1L, "GERENTE", p);
    }

    private Integer idDe(String json) {
        return JsonPath.read(json, "$.id");
    }

    @Test
    @DisplayName("GES-01 catalogo: el gerente crea bajo el umbral (pedido automatico), el empleado actualiza y el gerente elimina")
    void catalogo() throws Exception {
        String cuerpo = "{\"nombre\":\"Arena sanitaria 10 kg\",\"precio\":8990,\"stock\":3,\"umbralStock\":5,"
                + "\"categoria\":\"Accesorios\",\"sucursal\":\"Maipu\"}";
        mvc.perform(empleado(post("/api/productos").contentType(MediaType.APPLICATION_JSON).content(cuerpo)))
                .andExpect(status().isForbidden());
        Integer id = idDe(mvc.perform(gerente(post("/api/productos").contentType(MediaType.APPLICATION_JSON).content(cuerpo)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString());
        assertThat(pedidos.findAll()).hasSize(1);

        mvc.perform(empleado(get("/api/productos/stock-bajo")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._embedded.productos[0].nombre").value("Arena sanitaria 10 kg"))
                .andExpect(jsonPath("$._embedded.productos[0]._links['pedidos-pendientes'].href").exists());
        mvc.perform(empleado(put("/api/productos/" + id).contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo.replace("\"stock\":3", "\"stock\":30"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stock").value(30));
        mvc.perform(cliente(get("/api/productos/categoria/Accesorios")))
                .andExpect(jsonPath("$._embedded.productos.length()").value(1));
        mvc.perform(cliente(get("/api/productos")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._links.self.href").exists());

        mvc.perform(gerente(delete("/api/productos/" + alimento.getId()))).andExpect(status().isNoContent());
        mvc.perform(cliente(get("/api/productos/" + alimento.getId()))).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("GES-02 datos invalidos en un producto responden 400")
    void productoInvalido() throws Exception {
        mvc.perform(gerente(post("/api/productos").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"\",\"precio\":-1,\"stock\":-5,\"umbralStock\":1,\"categoria\":\"X\",\"sucursal\":\"Maipu\"}")))
                .andExpect(status().isBadRequest());
        mvc.perform(gerente(post("/api/productos").contentType(MediaType.APPLICATION_JSON).content("{no es json")))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("GES-03 ventas: el personal ve todas, el cliente solo las suyas")
    void ventas() throws Exception {
        Integer ventaId = idDe(mvc.perform(cliente(post("/api/ventas").param("usuarioId", String.valueOf(CLIENTE_A))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"productosIds\":[" + alimento.getId() + "]}")))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString());

        mvc.perform(empleado(get("/api/ventas"))).andExpect(status().isOk())
                .andExpect(jsonPath("$._embedded.ventas.length()").value(1));
        mvc.perform(cliente(get("/api/ventas"))).andExpect(status().isForbidden());
        mvc.perform(cliente(get("/api/ventas/" + ventaId))).andExpect(status().isOk())
                .andExpect(jsonPath("$._links['ventas-usuario'].href").exists());
        mvc.perform(como(CLIENTE_B, "CLIENTE", get("/api/ventas/" + ventaId))).andExpect(status().isForbidden());
        mvc.perform(cliente(get("/api/ventas/usuario/" + CLIENTE_A)))
                .andExpect(jsonPath("$._embedded.ventas[0].puntosGanados").value(15));
        mvc.perform(cliente(post("/api/ventas").param("usuarioId", String.valueOf(CLIENTE_A))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"productosIds\":[]}")))
                .andExpect(status().isBadRequest());
        mvc.perform(cliente(post("/api/ventas").param("usuarioId", String.valueOf(CLIENTE_A))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"productosIds\":[99999]}")))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("GES-04 puntos: el gerente bonifica, el cliente consulta y otro cliente no puede verlos")
    void recompensas() throws Exception {
        Integer id = idDe(mvc.perform(gerente(post("/api/recompensas/usuario/" + CLIENTE_A)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"puntos\":100,\"descripcion\":\"Campana de adopcion\"}")))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString());

        mvc.perform(cliente(get("/api/recompensas/" + id)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._links.puntos.href").exists())
                .andExpect(jsonPath("$._links.eliminar").doesNotExist());
        mvc.perform(como(CLIENTE_B, "CLIENTE", get("/api/recompensas/" + id))).andExpect(status().isForbidden());
        mvc.perform(cliente(get("/api/recompensas/usuario/" + CLIENTE_A)))
                .andExpect(jsonPath("$._embedded.recompensas.length()").value(1));
        mvc.perform(cliente(get("/api/recompensas/usuario/" + CLIENTE_A + "/total"))).andExpect(jsonPath("$.puntos").value(100));
        mvc.perform(cliente(post("/api/recompensas/usuario/" + CLIENTE_A)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"puntos\":100000}")))
                .andExpect(status().isForbidden());
        mvc.perform(gerente(delete("/api/recompensas/" + id))).andExpect(status().isNoContent());
        mvc.perform(gerente(delete("/api/recompensas/99999"))).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("GES-05 bandeja: marcar como leida quita la accion y deja la bandeja sin pendientes")
    void notificaciones() throws Exception {
        Integer id = idDe(mvc.perform(empleado(post("/api/notificaciones/usuario/" + CLIENTE_A)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"mensaje\":\"Su mascota esta lista\",\"tipo\":\"Aviso\"}")))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString());

        mvc.perform(cliente(get("/api/notificaciones/" + id)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._links['marcar-leida'].href").exists());
        mvc.perform(como(CLIENTE_B, "CLIENTE", put("/api/notificaciones/" + id + "/leida"))).andExpect(status().isForbidden());
        mvc.perform(cliente(put("/api/notificaciones/" + id + "/leida")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.leida").value(true))
                .andExpect(jsonPath("$._links['marcar-leida']").doesNotExist());
        mvc.perform(cliente(get("/api/notificaciones/usuario/" + CLIENTE_A).param("soloNoLeidas", "true")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._embedded").doesNotExist());
        mvc.perform(gerente(delete("/api/notificaciones/" + id))).andExpect(status().isNoContent());
    }

    @Test
    @DisplayName("GES-06 pedidos: consultar uno, recibirlo dos veces es conflicto y un pedido inexistente es 404")
    void pedidos() throws Exception {
        alimento.setStock(5);
        mvc.perform(cliente(post("/api/ventas").param("usuarioId", String.valueOf(CLIENTE_A))
                .contentType(MediaType.APPLICATION_JSON).content("{\"productosIds\":[" + alimento.getId() + "]}")))
                .andExpect(status().isCreated());
        Long pedidoId = pedidos.findAll().get(0).getId();

        mvc.perform(empleado(get("/api/pedidos/" + pedidoId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._links.producto.href").exists());
        mvc.perform(empleado(put("/api/pedidos/" + pedidoId + "/recibir"))).andExpect(status().isOk());
        mvc.perform(empleado(put("/api/pedidos/" + pedidoId + "/recibir")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("El pedido ya fue recibido"));
        mvc.perform(empleado(get("/api/pedidos/99999"))).andExpect(status().isNotFound());
        mvc.perform(cliente(get("/api/pedidos"))).andExpect(status().isForbidden());
    }
}
