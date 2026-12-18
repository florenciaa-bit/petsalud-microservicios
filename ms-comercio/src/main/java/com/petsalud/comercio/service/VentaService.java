package com.petsalud.comercio.service;

import com.petsalud.common.web.ConflictoException;
import com.petsalud.comercio.entity.Producto;
import com.petsalud.comercio.entity.Venta;
import com.petsalud.comercio.repository.VentaRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class VentaService {

    private final VentaRepository repositorio;
    private final ProductoService productos;
    private final PedidoService pedidos;
    private final RecompensaService recompensas;
    private final NotificacionService notificaciones;
    private final Clock reloj;
    private final BigDecimal pesosPorPunto;

    public VentaService(VentaRepository repositorio, ProductoService productos, PedidoService pedidos,
                        RecompensaService recompensas, NotificacionService notificaciones, Clock reloj,
                        @Value("${app.puntos.pesos-por-punto:1000}") int pesosPorPunto) {
        this.repositorio = repositorio;
        this.productos = productos;
        this.pedidos = pedidos;
        this.recompensas = recompensas;
        this.notificaciones = notificaciones;
        this.reloj = reloj;
        this.pesosPorPunto = BigDecimal.valueOf(pesosPorPunto);
    }

    /**
     * Registra la venta en una sola transaccion: valida y descuenta stock, calcula el total,
     * asigna puntos, genera pedidos a proveedores si algun producto queda bajo el umbral y
     * notifica al cliente. Si algo falla, no se guarda nada.
     */
    @Transactional
    public Venta realizar(Long usuarioId, List<Long> productosIds) {
        if (productosIds == null || productosIds.isEmpty()) {
            throw new IllegalArgumentException("La venta debe incluir al menos un producto");
        }
        // Cantidad pedida por producto (un ID repetido es otra unidad)
        Map<Long, Long> cantidades = productosIds.stream()
                .collect(Collectors.groupingBy(Function.identity(), LinkedHashMap::new, Collectors.counting()));

        List<Producto> vendidos = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;
        for (Map.Entry<Long, Long> item : cantidades.entrySet()) {
            Producto producto = productos.buscar(item.getKey());
            int cantidad = item.getValue().intValue();
            if (producto.getStock() < cantidad) {
                throw new ConflictoException("Stock insuficiente para " + producto.getNombre());
            }
            producto.setStock(producto.getStock() - cantidad);
            for (int i = 0; i < cantidad; i++) {
                vendidos.add(producto);
            }
            total = total.add(producto.getPrecio().multiply(BigDecimal.valueOf(cantidad)));
        }

        int puntos = total.divideToIntegralValue(pesosPorPunto).intValue();
        Venta venta = repositorio.save(Venta.builder()
                .usuarioId(usuarioId)
                .fecha(LocalDateTime.now(reloj))
                .total(total)
                .puntosGanados(puntos)
                .productos(vendidos)
                .build());

        if (puntos > 0) {
            recompensas.asignar(usuarioId, puntos, "Puntos por compra #" + venta.getId());
        }
        vendidos.stream().distinct().forEach(pedidos::revisarStock);
        notificaciones.enviar(usuarioId, "Compra registrada por $" + total.toPlainString()
                + ". Ganaste " + puntos + " puntos.", "Compra");
        return venta;
    }

    public Optional<Venta> obtener(Long id) {
        return repositorio.findById(id);
    }

    public List<Venta> listarPorUsuario(Long usuarioId) {
        return repositorio.findByUsuarioId(usuarioId);
    }

    public List<Venta> listar() {
        return repositorio.findAll();
    }
}
