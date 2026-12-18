package com.petsalud.comercio.repository;

import com.petsalud.comercio.dto.ProductoVendido;
import com.petsalud.comercio.dto.VentasCategoria;
import com.petsalud.comercio.entity.Venta;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface VentaRepository extends JpaRepository<Venta, Long> {

    List<Venta> findByUsuarioId(Long usuarioId);

    /** Productos ordenados por unidades vendidas. Consulta parametrizada, sin concatenar SQL. */
    @Query("""
            select new com.petsalud.comercio.dto.ProductoVendido(p.id, p.nombre, p.categoria, count(p), sum(p.precio))
            from Venta v join v.productos p
            group by p.id, p.nombre, p.categoria
            order by count(p) desc""")
    List<ProductoVendido> productosMasVendidos(Pageable pagina);

    @Query("""
            select new com.petsalud.comercio.dto.VentasCategoria(p.categoria, count(p), sum(p.precio))
            from Venta v join v.productos p
            group by p.categoria
            order by sum(p.precio) desc""")
    List<VentasCategoria> ventasPorCategoria();
}
