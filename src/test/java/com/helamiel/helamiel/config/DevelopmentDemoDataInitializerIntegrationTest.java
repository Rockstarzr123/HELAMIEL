package com.helamiel.helamiel.config;

import com.helamiel.helamiel.repository.ProductoRepository;
import com.helamiel.helamiel.repository.RutaRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(properties = {
        "HELAMIEL_ADMIN_USER=demo-admin",
        "HELAMIEL_ADMIN_PASSWORD=DemoPass123"
})
@ActiveProfiles("dev")
class DevelopmentDemoDataInitializerIntegrationTest {

    @Autowired
    private ProductoRepository productoRepository;

    @Autowired
    private RutaRepository rutaRepository;

    @Autowired
    private DevelopmentDemoDataInitializer initializer;

    @Test
    void seedsDemoCatalogAndRoutesOnceInDevelopment() {
        assertEquals(10, productoRepository.count());
        assertEquals(8, rutaRepository.count());
        assertTrue(productoRepository.findAll().stream().anyMatch(producto -> !producto.isEstado()));

        initializer.run();

        assertEquals(10, productoRepository.count());
        assertEquals(8, rutaRepository.count());
    }
}
