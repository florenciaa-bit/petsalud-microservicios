package com.petsalud.comercio.service;

import com.petsalud.common.web.ConflictoException;
import com.petsalud.comercio.entity.EstadoPedido;
import com.petsalud.comercio.entity.PedidoProveedor;
import com.petsalud.comercio.entity.Producto;
import com.petsalud.comercio.repository.PedidoProveedorRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Clock;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Reposicion automatica de inventario. */
@ExtendWith(MockitoExtension.class)
class PedidoServiceTest {

    @Mock private PedidoProveedorRepository repositorio;

    private PedidoService servicio;
    private Producto producto;

    @BeforeEach
    void preparar() {
        servicio = new PedidoService(repositorio, Clock.systemUTC(), 3);
        producto = Producto.builder().id(1L).nombre("Alimento").precio(BigDecimal.TEN).stock(4).umbralStock(5).categoria("Alimentos").build();
    }

    @Test
    @DisplayName("PED-U1 bajo el umbral genera un pedido de umbral x factor unidades")
    void generaPedido() {
        when(repositorio.existsByProductoIdAndEstado(1L, EstadoPedido.PENDIENTE)).thenReturn(false);
        when(repositorio.save(any(PedidoProveedor.class))).thenAnswer(i -> i.getArgument(0));

        Optional<PedidoProveedor> pedido = servicio.revisarStock(producto);

        assertThat(pedido).isPresent();
        assertThat(pedido.get().getCantidad()).isEqualTo(15);
        assertThat(pedido.get().getEstado()).isEqualTo(EstadoPedido.PENDIENTE);
    }

    @Test
    @DisplayName("PED-U2 no duplica pedidos pendientes ni pide si el stock alcanza")
    void sinPedido() {
        when(repositorio.existsByProductoIdAndEstado(1L, EstadoPedido.PENDIENTE)).thenReturn(true);
        assertThat(servicio.revisarStock(producto)).isEmpty();

        producto.setStock(20);
        assertThat(servicio.revisarStock(producto)).isEmpty();
        verify(repositorio, never()).save(any());
    }

    @Test
    @DisplayName("PED-U3 recibir suma el stock; recibir dos veces es conflicto")
    void recibir() {
        PedidoProveedor pedido = PedidoProveedor.builder().id(9L).producto(producto).cantidad(15).estado(EstadoPedido.PENDIENTE).build();
        when(repositorio.findById(9L)).thenReturn(Optional.of(pedido));
        when(repositorio.save(pedido)).thenReturn(pedido);

        servicio.recibir(9L);

        assertThat(producto.getStock()).isEqualTo(19);
        assertThat(pedido.getEstado()).isEqualTo(EstadoPedido.RECIBIDO);
        assertThatThrownBy(() -> servicio.recibir(9L)).isInstanceOf(ConflictoException.class);
    }
}
