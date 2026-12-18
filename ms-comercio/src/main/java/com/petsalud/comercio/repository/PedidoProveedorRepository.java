package com.petsalud.comercio.repository;

import com.petsalud.comercio.entity.EstadoPedido;
import com.petsalud.comercio.entity.PedidoProveedor;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PedidoProveedorRepository extends JpaRepository<PedidoProveedor, Long> {

    boolean existsByProductoIdAndEstado(Long productoId, EstadoPedido estado);

    List<PedidoProveedor> findByEstadoOrderByFechaDesc(EstadoPedido estado);
}
