package com.petsalud.comercio.service;

import com.petsalud.comercio.dto.ProductoVendido;
import com.petsalud.comercio.dto.VentasCategoria;
import com.petsalud.comercio.repository.VentaRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.util.List;

/** Reportes de demanda y tendencias de compra para la gerencia. */
@Service
public class ReporteService {

    private final VentaRepository ventas;

    public ReporteService(VentaRepository ventas) {
        this.ventas = ventas;
    }

    public List<ProductoVendido> productosMasVendidos(int top) {
        if (top < 1 || top > 50) {
            throw new IllegalArgumentException("El parametro top debe estar entre 1 y 50");
        }
        return ventas.productosMasVendidos(PageRequest.of(0, top));
    }

    public List<VentasCategoria> ventasPorCategoria() {
        return ventas.ventasPorCategoria();
    }
}
