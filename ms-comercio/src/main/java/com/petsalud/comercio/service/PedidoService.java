package com.petsalud.comercio.service;

import com.petsalud.common.web.ConflictoException;
import com.petsalud.common.web.RecursoNoEncontradoException;
import com.petsalud.comercio.entity.EstadoPedido;
import com.petsalud.comercio.entity.PedidoProveedor;
import com.petsalud.comercio.entity.Producto;
import com.petsalud.comercio.repository.PedidoProveedorRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/** Pedidos automaticos a proveedores cuando el stock de un producto llega a su umbral. */
@Service
public class PedidoService {

    private static final Logger log = LoggerFactory.getLogger(PedidoService.class);

    private final PedidoProveedorRepository repositorio;
    private final Clock reloj;
    private final int factorReposicion;

    public PedidoService(PedidoProveedorRepository repositorio, Clock reloj,
                         @Value("${app.pedidos.factor-reposicion:3}") int factorReposicion) {
        this.repositorio = repositorio;
        this.reloj = reloj;
        this.factorReposicion = factorReposicion;
    }

    /** Crea un pedido si el producto esta bajo el umbral y no tiene otro pendiente. */
    @Transactional
    public Optional<PedidoProveedor> revisarStock(Producto producto) {
        if (!producto.bajoUmbral() || repositorio.existsByProductoIdAndEstado(producto.getId(), EstadoPedido.PENDIENTE)) {
            return Optional.empty();
        }
        int cantidad = Math.max(producto.getUmbralStock(), 1) * factorReposicion;
        PedidoProveedor pedido = repositorio.save(PedidoProveedor.builder()
                .producto(producto)
                .cantidad(cantidad)
                .fecha(LocalDateTime.now(reloj))
                .estado(EstadoPedido.PENDIENTE)
                .build());
        log.info("PEDIDO_AUTOMATICO producto={} stock={} cantidad={}", producto.getId(), producto.getStock(), cantidad);
        return Optional.of(pedido);
    }

    /** Registra la llegada del pedido y suma las unidades al stock. */
    @Transactional
    public PedidoProveedor recibir(Long id) {
        PedidoProveedor pedido = repositorio.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Pedido no encontrado"));
        if (pedido.getEstado() == EstadoPedido.RECIBIDO) {
            throw new ConflictoException("El pedido ya fue recibido");
        }
        Producto producto = pedido.getProducto();
        producto.setStock(producto.getStock() + pedido.getCantidad());
        pedido.setEstado(EstadoPedido.RECIBIDO);
        pedido.setFechaRecepcion(LocalDateTime.now(reloj));
        return repositorio.save(pedido);
    }

    public Optional<PedidoProveedor> obtener(Long id) {
        return repositorio.findById(id);
    }

    public List<PedidoProveedor> listar() {
        return repositorio.findAll();
    }

    public List<PedidoProveedor> listarPendientes() {
        return repositorio.findByEstadoOrderByFechaDesc(EstadoPedido.PENDIENTE);
    }
}
