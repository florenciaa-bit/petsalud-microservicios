package com.petsalud.comercio.config;

import com.petsalud.comercio.entity.Producto;
import com.petsalud.comercio.repository.ProductoRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

/** Catalogo inicial para la demostracion, repartido en las 4 sucursales. Solo se carga si la tabla de productos esta vacia. */
@Component
@ConditionalOnProperty(name = "app.datos-demo", havingValue = "true", matchIfMissing = true)
public class DatosDemo implements CommandLineRunner {

    private final ProductoRepository productos;

    public DatosDemo(ProductoRepository productos) {
        this.productos = productos;
    }

    @Override
    public void run(String... args) {
        if (productos.count() > 0) {
            return;
        }
        productos.saveAll(List.of(
                producto("Royal Canin Adulto 3 kg", "Alimento balanceado para perros adultos", 15990, 25, 5, "Alimentos", "Providencia"),
                producto("Royal Canin Adulto 3 kg", "Alimento balanceado para perros adultos", 15990, 18, 5, "Alimentos", "Vina del Mar"),
                producto("Pro Plan Cachorro 3 kg", "Alimento para cachorros de raza mediana", 17490, 20, 5, "Alimentos", "Las Condes"),
                producto("Hill's Prescription Diet k/d 1,5 kg", "Dieta renal para gatos", 24990, 12, 4, "Alimentos", "Maipu"),
                producto("Bravecto 10-20 kg", "Antiparasitario externo de 12 semanas", 32990, 6, 5, "Medicamentos", "Providencia"),
                producto("Seresto collar perro grande", "Collar antiparasitario de 8 meses", 39990, 8, 3, "Accesorios", "Las Condes"),
                producto("Cama ortopedica mediana", "Cama de espuma viscoelastica", 29990, 10, 2, "Accesorios", "Maipu"),
                producto("Bano y corte canino", "Servicio de peluqueria para perro mediano", 18000, 999, 0, "Servicios", "Providencia")));
    }

    private Producto producto(String nombre, String descripcion, int precio, int stock, int umbral, String categoria,
                              String sucursal) {
        return Producto.builder().nombre(nombre).descripcion(descripcion).precio(BigDecimal.valueOf(precio))
                .stock(stock).umbralStock(umbral).categoria(categoria).sucursal(sucursal).build();
    }
}
