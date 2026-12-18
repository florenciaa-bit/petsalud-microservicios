package com.petsalud.comercio.service;

import com.petsalud.common.web.RecursoNoEncontradoException;
import com.petsalud.comercio.entity.Producto;
import com.petsalud.comercio.repository.ProductoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class ProductoService {

    private final ProductoRepository repositorio;
    private final PedidoService pedidos;

    public ProductoService(ProductoRepository repositorio, PedidoService pedidos) {
        this.repositorio = repositorio;
        this.pedidos = pedidos;
    }

    @Transactional
    public Producto agregar(Producto producto) {
        producto.setId(null);
        Producto guardado = repositorio.save(producto);
        pedidos.revisarStock(guardado);
        return guardado;
    }

    public Optional<Producto> obtener(Long id) {
        return repositorio.findById(id);
    }

    public Producto buscar(Long id) {
        return repositorio.findById(id).orElseThrow(() -> new RecursoNoEncontradoException("Producto no encontrado"));
    }

    @Transactional
    public Producto actualizar(Long id, Producto datos) {
        Producto producto = buscar(id);
        producto.setNombre(datos.getNombre());
        producto.setDescripcion(datos.getDescripcion());
        producto.setPrecio(datos.getPrecio());
        producto.setStock(datos.getStock());
        producto.setUmbralStock(datos.getUmbralStock());
        producto.setCategoria(datos.getCategoria());
        producto.setSucursal(datos.getSucursal());
        Producto guardado = repositorio.save(producto);
        pedidos.revisarStock(guardado);
        return guardado;
    }

    @Transactional
    public void eliminar(Long id) {
        repositorio.delete(buscar(id));
    }

    public List<Producto> listar() {
        return repositorio.findAll();
    }

    public List<Producto> listarPorCategoria(String categoria) {
        return repositorio.findByCategoria(categoria);
    }

    public List<Producto> listarPorSucursal(String sucursal) {
        return repositorio.findBySucursal(sucursal);
    }

    public List<Producto> listarBajoUmbral() {
        return repositorio.findBajoUmbral();
    }
}
