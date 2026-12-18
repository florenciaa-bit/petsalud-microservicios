package com.petsalud.comercio.service;

import com.petsalud.common.web.ConflictoException;
import com.petsalud.comercio.entity.Producto;
import com.petsalud.comercio.entity.Venta;
import com.petsalud.comercio.repository.VentaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Reglas de la venta: stock, total, puntos, pedidos automaticos y notificacion. */
@ExtendWith(MockitoExtension.class)
class VentaServiceTest {

    @Mock private VentaRepository repositorio;
    @Mock private ProductoService productos;
    @Mock private PedidoService pedidos;
    @Mock private RecompensaService recompensas;
    @Mock private NotificacionService notificaciones;

    private VentaService servicio;
    private Producto alimento;
    private Producto antiparasitario;

    @BeforeEach
    void preparar() {
        Clock reloj = Clock.fixed(Instant.parse("2026-12-15T12:00:00Z"), ZoneId.of("UTC"));
        servicio = new VentaService(repositorio, productos, pedidos, recompensas, notificaciones, reloj, 1000);
        alimento = Producto.builder().id(1L).nombre("Alimento").precio(new BigDecimal("15990")).stock(10).umbralStock(5).categoria("Alimentos").build();
        antiparasitario = Producto.builder().id(3L).nombre("Bravecto").precio(new BigDecimal("32990")).stock(1).umbralStock(5).categoria("Medicamentos").build();
    }

    @Test
    @DisplayName("VEN-U1 descuenta stock, calcula total y asigna 1 punto por cada $1.000")
    void ventaCompleta() {
        when(productos.buscar(1L)).thenReturn(alimento);
        when(productos.buscar(3L)).thenReturn(antiparasitario);
        when(repositorio.save(any(Venta.class))).thenAnswer(i -> {
            Venta v = i.getArgument(0);
            v.setId(50L);
            return v;
        });

        Venta venta = servicio.realizar(7L, List.of(1L, 1L, 3L));

        assertThat(venta.getTotal()).isEqualByComparingTo("64970");
        assertThat(venta.getPuntosGanados()).isEqualTo(64);
        assertThat(venta.getProductos()).hasSize(3);
        assertThat(alimento.getStock()).isEqualTo(8);
        assertThat(antiparasitario.getStock()).isZero();
        verify(recompensas).asignar(7L, 64, "Puntos por compra #50");
        verify(notificaciones).enviar(eq(7L), contains("64970"), eq("Compra"));
    }

    @Test
    @DisplayName("VEN-U2 revisa el stock de cada producto vendido para generar pedidos")
    void revisaPedidos() {
        when(productos.buscar(1L)).thenReturn(alimento);
        when(productos.buscar(3L)).thenReturn(antiparasitario);
        when(repositorio.save(any(Venta.class))).thenAnswer(i -> i.getArgument(0));

        servicio.realizar(7L, List.of(1L, 1L, 3L));

        verify(pedidos).revisarStock(alimento);
        verify(pedidos).revisarStock(antiparasitario);
        verify(pedidos, times(2)).revisarStock(any());
    }

    @Test
    @DisplayName("VEN-U3 sin stock suficiente responde conflicto y no guarda nada")
    void sinStock() {
        when(productos.buscar(3L)).thenReturn(antiparasitario);

        assertThatThrownBy(() -> servicio.realizar(7L, List.of(3L, 3L)))
                .isInstanceOf(ConflictoException.class).hasMessageContaining("Bravecto");
        verify(repositorio, never()).save(any());
        verify(recompensas, never()).asignar(anyLong(), anyInt(), anyString());
    }

    @Test
    @DisplayName("VEN-U4 una venta vacia es invalida")
    void ventaVacia() {
        assertThatThrownBy(() -> servicio.realizar(7L, List.of())).isInstanceOf(IllegalArgumentException.class);
    }
}
