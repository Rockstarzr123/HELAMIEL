package com.helamiel.helamiel.config;

import com.helamiel.helamiel.model.Producto;
import com.helamiel.helamiel.model.Ruta;
import com.helamiel.helamiel.repository.ProductoRepository;
import com.helamiel.helamiel.repository.RutaRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Component
@Profile("dev")
public class DevelopmentDemoDataInitializer implements CommandLineRunner {

    private final ProductoRepository productoRepository;
    private final RutaRepository rutaRepository;

    public DevelopmentDemoDataInitializer(ProductoRepository productoRepository,
                                          RutaRepository rutaRepository) {
        this.productoRepository = productoRepository;
        this.rutaRepository = rutaRepository;
    }

    @Override
    public void run(String... args) {
        if (productoRepository.count() == 0) {
            productoRepository.saveAll(productosDeDemostracion());
        }

        if (rutaRepository.count() == 0) {
            rutaRepository.saveAll(rutasDeDemostracion());
        }
    }

    private List<Producto> productosDeDemostracion() {
        return List.of(
                producto("Helado artesanal de vainilla", "Helado cremoso con sabor clásico de vainilla.",
                        "Helados", "6500.00", 18, true),
                producto("Chocolate oscuro", "Helado de chocolate con sabor intenso.",
                        "Helados", "7200.00", 12, true),
                producto("Fresa y crema", "Mezcla suave de fresa con crema.",
                        "Helados", "6900.00", 15, true),
                producto("Mango con maracuyá", "Combinación frutal de mango y maracuyá.",
                        "Helados", "7100.00", 10, true),
                producto("Pistacho tostado", "Helado de pistacho para la selección especial.",
                        "Helados", "8900.00", 6, true),
                producto("Paleta de limón", "Paleta refrescante con sabor a limón.",
                        "Paletas", "4200.00", 20, true),
                producto("Paleta de frutos rojos", "Paleta frutal de frutos rojos.",
                        "Paletas", "4500.00", 0, true),
                producto("Malteada de café", "Bebida fría preparada con café y helado.",
                        "Bebidas", "8500.00", 8, true),
                producto("Topping de brownie", "Porción de brownie para acompañar el postre.",
                        "Toppings", "2500.00", 24, true),
                producto("Galleta artesanal", "Galleta horneada para acompañar los productos.",
                        "Complementos", "3200.00", 0, false)
        );
    }

    private List<Ruta> rutasDeDemostracion() {
        return List.of(
                new Ruta("Centro HELAMIEL", "Barrio Laureles", 4.8),
                new Ruta("Obrador de prueba", "Punto de venta norte", 6.2),
                new Ruta("Plaza del Parque", "Punto de venta centro", 3.4),
                new Ruta("Punto de venta centro", "Barrio Jardín", 5.1),
                new Ruta("Punto de venta norte", "Zona de la Estación", 7.3),
                new Ruta("Bodega de prueba", "Punto de venta sur", 8.6),
                new Ruta("Punto de venta sur", "Mercado Artesanal", 2.7),
                new Ruta("Obrador de prueba", "Centro Cultural", 4.2)
        );
    }

    private Producto producto(String nombre, String descripcion, String categoria, String precio,
                              int stock, boolean activo) {
        Producto producto = new Producto(nombre, descripcion, categoria, new BigDecimal(precio), stock,
                LocalDateTime.now());
        producto.setEstado(activo);
        return producto;
    }
}
