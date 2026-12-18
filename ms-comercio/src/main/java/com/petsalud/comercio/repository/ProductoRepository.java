package com.petsalud.comercio.repository;

import com.petsalud.comercio.entity.Producto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface ProductoRepository extends JpaRepository<Producto, Long> {

    List<Producto> findByCategoria(String categoria);

    List<Producto> findBySucursal(String sucursal);

    @Query("select p from Producto p where p.stock <= p.umbralStock")
    List<Producto> findBajoUmbral();
}
