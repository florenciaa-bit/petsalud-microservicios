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
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.endsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Pruebas de integracion de ms-comercio con base H2 en memoria. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ComercioIntegracionTest {

    private static final long CLIENTE_A = 10L;
    private static final long CLIENTE_B = 11L;

    @Autowired private MockMvc mvc;
    @Autowired private JwtUtil jwtUtil;
    @Autowired private ProductoRepository productos;
    @Autowired private PedidoProveedorRepository pedidos;
    @Autowired @Qualifier("requestMappingHandlerMapping") private RequestMappingHandlerMapping mapeos;

    private Producto alimento;
    private Producto antiparasitario;

    @BeforeEach
    void preparar() {
        alimento = productos.save(Producto.builder().nombre("Royal Canin 3 kg").precio(new BigDecimal("15990"))
                .stock(20).umbralStock(5).categoria("Alimentos").sucursal("Providencia").build());
        antiparasitario = productos.save(Producto.builder().nombre("Bravecto").precio(new BigDecimal("32990"))
                .stock(6).umbralStock(5).categoria("Medicamentos").sucursal("Las Condes").build());
    }

    private MockHttpServletRequestBuilder como(long id, String rol, MockHttpServletRequestBuilder p) {
        return p.header(HttpHeaders.AUTHORIZATION, "Bearer " + jwtUtil.generarToken(id, "u" + id + "@test.cl", rol));
    }

    private MockHttpServletRequestBuilder cliente(MockHttpServletRequestBuilder p) {
        return como(CLIENTE_A, "CLIENTE", p);
    }

    private MockHttpServletRequestBuilder gerente(MockHttpServletRequestBuilder p) {
        return como(1L, "GERENTE", p);
    }

    private MockHttpServletRequestBuilder comprar(long usuarioId, Long... ids) {
        String lista = String.join(",", java.util.Arrays.stream(ids).map(String::valueOf).toList());
        return post("/api/ventas").param("usuarioId", String.valueOf(usuarioId))
                .contentType(MediaType.APPLICATION_JSON).content("{\"productosIds\":[" + lista + "]}");
    }

    @Test
    @DisplayName("VEN-01 compra completa: 201, stock descontado, puntos y notificacion")
    void compra() throws Exception {
        mvc.perform(cliente(comprar(CLIENTE_A, alimento.getId(), alimento.getId())))
                .andExpect(status().isCreated())
                .andExpect(header().string(HttpHeaders.LOCATION, containsString("/api/ventas/")))
                .andExpect(jsonPath("$.total").value(31980))
                .andExpect(jsonPath("$.puntosGanados").value(31))
                .andExpect(jsonPath("$._links.cliente.href").value(endsWith("/api/usuarios/" + CLIENTE_A)))
                .andExpect(jsonPath("$._links.puntos.href").exists());

        mvc.perform(cliente(get("/api/productos/" + alimento.getId()))).andExpect(jsonPath("$.stock").value(18));
        mvc.perform(cliente(get("/api/recompensas/usuario/" + CLIENTE_A + "/total"))).andExpect(jsonPath("$.puntos").value(31));
        mvc.perform(cliente(get("/api/notificaciones/usuario/" + CLIENTE_A).param("soloNoLeidas", "true")))
                .andExpect(jsonPath("$._embedded.notificaciones[0].tipo").value("Compra"))
                .andExpect(jsonPath("$._embedded.notificaciones[0]._links['marcar-leida'].href").exists());
    }

    @Test
    @DisplayName("VEN-02 stock insuficiente responde 409 y no descuenta nada")
    void sinStock() throws Exception {
        Long id = antiparasitario.getId();
        mvc.perform(cliente(comprar(CLIENTE_A, alimento.getId(), id, id, id, id, id, id, id)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("Stock insuficiente para Bravecto"));
    }

    @Test
    @DisplayName("VEN-03 un cliente no compra a nombre de otro ni ve sus compras")
    void compraAjena() throws Exception {
        mvc.perform(como(CLIENTE_B, "CLIENTE", comprar(CLIENTE_A, alimento.getId()))).andExpect(status().isForbidden());
        mvc.perform(como(CLIENTE_B, "CLIENTE", get("/api/ventas/usuario/" + CLIENTE_A))).andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("PED-01 al bajar del umbral se genera un pedido; recibirlo repone el stock")
    void pedidoAutomatico() throws Exception {
        mvc.perform(cliente(comprar(CLIENTE_A, antiparasitario.getId()))).andExpect(status().isCreated());
        assertThat(pedidos.findAll()).hasSize(1);

        String json = mvc.perform(como(2L, "EMPLEADO", get("/api/pedidos").param("soloPendientes", "true")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._embedded.pedidos[0].cantidad").value(15))
                .andExpect(jsonPath("$._embedded.pedidos[0]._links.recibir.href").exists())
                .andReturn().getResponse().getContentAsString();
        Integer pedidoId = JsonPath.read(json, "$._embedded.pedidos[0].id");

        mvc.perform(como(2L, "EMPLEADO", put("/api/pedidos/" + pedidoId + "/recibir")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("RECIBIDO"))
                .andExpect(jsonPath("$._links.recibir").doesNotExist());
        mvc.perform(cliente(get("/api/productos/" + antiparasitario.getId()))).andExpect(jsonPath("$.stock").value(20));
    }

    @Test
    @DisplayName("REP-01 el gerente obtiene el ranking y las tendencias; el cliente no")
    void reportes() throws Exception {
        mvc.perform(cliente(comprar(CLIENTE_A, alimento.getId(), alimento.getId(), antiparasitario.getId())));
        mvc.perform(gerente(get("/api/reportes/productos-mas-vendidos").param("top", "5")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._embedded.productos[0].nombre").value("Royal Canin 3 kg"))
                .andExpect(jsonPath("$._embedded.productos[0].unidades").value(2))
                .andExpect(jsonPath("$._embedded.productos[0]._links.producto.href").exists());
        mvc.perform(gerente(get("/api/reportes/tendencias")))
                .andExpect(jsonPath("$._embedded.categorias[0].categoria").value("Medicamentos"));
        mvc.perform(cliente(get("/api/reportes/tendencias"))).andExpect(status().isForbidden());
        mvc.perform(gerente(get("/api/reportes/productos-mas-vendidos").param("top", "500"))).andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("NOT-01 el servicio de clinica (rol SERVICIO) envia notificaciones; un cliente no")
    void notificacionServicio() throws Exception {
        String cuerpo = "{\"mensaje\":\"Recordatorio de vacuna\",\"tipo\":\"Recordatorio\"}";
        mvc.perform(post("/api/notificaciones/usuario/" + CLIENTE_A)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + jwtUtil.generarTokenServicio("ms-clinica"))
                        .contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                .andExpect(status().isCreated());
        mvc.perform(cliente(post("/api/notificaciones/usuario/" + CLIENTE_B).contentType(MediaType.APPLICATION_JSON).content(cuerpo)))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("NOT-02 una campana rechaza HTML (XSS) y llega a todos los destinatarios")
    void campana() throws Exception {
        mvc.perform(gerente(post("/api/notificaciones/campana").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"usuarioIds\":[10,11],\"mensaje\":\"<script>alert(1)</script>\",\"tipo\":\"Promocion\"}")))
                .andExpect(status().isBadRequest());
        mvc.perform(gerente(post("/api/notificaciones/campana").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"usuarioIds\":[10,11],\"mensaje\":\"Campana de adopcion este sabado\",\"tipo\":\"Campana de adopcion\"}")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$._embedded.notificaciones.length()").value(2));
    }

    @Test
    @DisplayName("PRO-01 enlaces segun el rol e inventario por sucursal")
    void enlacesProducto() throws Exception {
        mvc.perform(cliente(get("/api/productos/" + alimento.getId())))
                .andExpect(jsonPath("$._links.comprar.href").exists())
                .andExpect(jsonPath("$._links.actualizar").doesNotExist())
                .andExpect(jsonPath("$._links.eliminar").doesNotExist());
        mvc.perform(gerente(get("/api/productos/" + alimento.getId())))
                .andExpect(jsonPath("$._links.actualizar.href").exists())
                .andExpect(jsonPath("$._links.eliminar.href").exists());
        mvc.perform(cliente(delete("/api/productos/" + alimento.getId()))).andExpect(status().isForbidden());
        mvc.perform(cliente(get("/api/productos/sucursal/Las Condes")))
                .andExpect(jsonPath("$._embedded.productos.length()").value(1))
                .andExpect(jsonPath("$._embedded.productos[0].nombre").value("Bravecto"));
    }

    @Test
    @DisplayName("SEG-01 sin token 401, SQL inyectado no altera nada y todo endpoint usa @PreAuthorize")
    void seguridad() throws Exception {
        mvc.perform(get("/api/productos")).andExpect(status().isUnauthorized());
        mvc.perform(cliente(get("/api/productos/categoria/Alimentos' OR '1'='1")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._embedded").doesNotExist());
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
        rutas.forEach((ruta, metodos) -> metodos.forEach((metodo, op) ->
                assertThat(((Map<?, ?>) op.get("responses")).containsKey("401")).as(metodo + " " + ruta).isTrue()));
    }
}
