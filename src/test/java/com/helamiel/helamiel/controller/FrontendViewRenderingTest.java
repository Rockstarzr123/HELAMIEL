package com.helamiel.helamiel.controller;

import com.helamiel.helamiel.model.Producto;
import com.helamiel.helamiel.repository.ProductoRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;

@SpringBootTest
@AutoConfigureMockMvc
class FrontendViewRenderingTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ProductoRepository productoRepository;

    @Test
    void loginPageShouldRenderWithSharedDesignAssets() throws Exception {
        mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Bienvenido de nuevo")))
                .andExpect(content().string(containsString("/css/admin.css")));
    }

    @Test
    @Transactional
    void adminPanelShouldRenderLiveCatalogSummary() throws Exception {
        Producto producto = new Producto(
                "Sabor para el resumen", "Producto de prueba", "Pruebas",
                new BigDecimal("4500.00"), 5, LocalDateTime.now());
        producto.setEstado(true);
        productoRepository.saveAndFlush(producto);

        mockMvc.perform(get("/panel")
                        .with(user("admin").roles("ADMIN"))
                        .sessionAttr("usuarioLogueado", "admin"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Pulso del obrador")))
                .andExpect(content().string(containsString("Productos activos")))
                .andExpect(content().string(containsString("Sabor para el resumen")));
    }

    @Test
    @Transactional
    void publicShowcaseShouldOnlyRenderActiveProducts() throws Exception {
        Producto visible = new Producto(
                "Sabor visible", "Disponible en la vitrina", "Pruebas",
                new BigDecimal("4500.00"), 5, LocalDateTime.now());
        visible.setEstado(true);
        productoRepository.saveAndFlush(visible);

        Producto hidden = new Producto(
                "Sabor inactivo", "No debe aparecer en la vitrina", "Pruebas",
                new BigDecimal("4500.00"), 5, LocalDateTime.now());
        hidden.setEstado(false);
        productoRepository.saveAndFlush(hidden);

        mockMvc.perform(get("/img/copa.png")).andExpect(status().isOk());
        mockMvc.perform(get("/vitrina"))
                .andExpect(content().string(containsString("Ingresar como admin")))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.header()
                        .string("Content-Security-Policy", containsString("frame-ancestors 'none'")))
                .andExpect(content().string(containsString("/img/copa.png")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Sabor visible")))
                .andExpect(content().string(not(containsString("Sabor inactivo"))));
    }

    @Test
    void routesPageShouldRenderWithSessionAndCsrfForm() throws Exception {
        mockMvc.perform(get("/")
                        .with(user("admin").roles("ADMIN"))
                        .sessionAttr("usuarioLogueado", "admin"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Registrar ruta")))
                .andExpect(content().string(containsString("name=\"origen\"")))
                .andExpect(content().string(containsString("name=\"_csrf\"")));
    }

    @Test
    void productsPageShouldRenderWithCatalogAndProductActions() throws Exception {
        mockMvc.perform(get("/productos")
                        .with(user("admin").roles("ADMIN"))
                        .sessionAttr("usuarioLogueado", "admin"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Gestión de Productos")))
                .andExpect(content().string(containsString("Productos con categoría")))
                .andExpect(content().string(containsString("Nuevo producto")));
    }

    @Test
    @Transactional
    void productsPageShouldRenderEditFormsWhenProductsExist() throws Exception {
        Producto producto = productoRepository.saveAndFlush(new Producto(
                "Helado de prueba", "Producto para validar la vista", "Pruebas",
                new BigDecimal("3500.00"), 5, LocalDateTime.now()));

        mockMvc.perform(get("/productos")
                        .with(user("admin").roles("ADMIN"))
                        .sessionAttr("usuarioLogueado", "admin"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Helado de prueba")))
                .andExpect(content().string(containsString("name=\"nombre\"")))
                .andExpect(content().string(containsString("nombreEdit" + producto.getId())));
    }

    @Test
    @Transactional
    void invalidProductEditShouldRenderItsFieldErrors() throws Exception {
        Producto producto = productoRepository.saveAndFlush(new Producto(
                "Helado de prueba", "Producto para validar la vista", "Pruebas",
                new BigDecimal("3500.00"), 5, LocalDateTime.now()));

        var flashAttributes = mockMvc.perform(post("/productos/editar/{idProducto}", producto.getId())
                        .with(user("admin").roles("ADMIN"))
                        .with(csrf())
                        .sessionAttr("usuarioLogueado", "admin")
                        .param("nombre", "")
                        .param("descripcion", "Descripción")
                        .param("categoria", "Pruebas")
                        .param("precio", "3500.00")
                        .param("stock", "5")
                        .param("estado", "true"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/productos"))
                .andReturn()
                .getFlashMap();

        mockMvc.perform(get("/productos")
                        .with(user("admin").roles("ADMIN"))
                        .sessionAttr("usuarioLogueado", "admin")
                        .flashAttrs(flashAttributes))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("data-abrir-modal=\"editar-" + producto.getId() + "\"")))
                .andExpect(content().string(containsString("El nombre es obligatorio.")));
    }
    @Test
    @Transactional
    void fotoEditableConservadaYValidada() throws Exception {
        var p = productoRepository.saveAndFlush(new Producto("Foto", "Prueba", "Helados",
                new BigDecimal("3500.00"), 3, LocalDateTime.now()));
        var bytes = new java.io.ByteArrayOutputStream();
        javax.imageio.ImageIO.write(new java.awt.image.BufferedImage(30,20,1), "png", bytes);
        for (int i = 0; i < 4; i++) {
            var request = org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                    .multipart("/productos/editar/" + p.getId());
            if (i != 1) request.file("imagen", i == 3 ? new byte[]{1,2} : bytes.toByteArray());
            var result = mockMvc.perform(request.with(user("admin").roles("ADMIN")).with(csrf())
                    .sessionAttr("usuarioLogueado","admin").param("nombre","Foto")
                    .param("precio","3500").param("stock","4").param("estado","true").param("categoria","Helados"))
                    .andExpect(redirectedUrl("/productos")).andReturn();
            org.junit.jupiter.api.Assertions.assertTrue(result.getFlashMap().containsKey(i == 3 ? "mensajeError" : "mensajeExito"));
            mockMvc.perform(get("/img/productos/" + p.getId())).andExpect(status().isOk())
                    .andExpect(content().contentType("image/jpeg"));
        }
    }
    @Autowired private com.helamiel.helamiel.repository.PedidoRepository pedidos;
    @Autowired private com.helamiel.helamiel.service.PedidoService servicio;

    private Producto helado() {
        var p = new Producto("Coco", "Prueba", "Helados", new BigDecimal("5000"), 3, LocalDateTime.now());
        p.setEstado(true);
        return productoRepository.saveAndFlush(p);
    }

    private String compra(Producto p, int cantidad) {
        return """
            {"referencia":"%s","cliente":"Cliente Demo","telefono":"0000000000","domicilio":true,
             "direccion":"Calle de muestra","items":[{"id":%d,"precio":5000,"cantidad":%d}]}
            """.formatted(java.util.UUID.randomUUID(),p.getId(),cantidad);
    }

    @Test @Transactional
    void pedidoUnicoYCancelacion() throws Exception {
        var p = helado();
        var body = compra(p,2);
        for (int n=0;n<2;n++)
            mockMvc.perform(post("/tienda/pedidos").with(csrf()).contentType("application/json").content(body))
                .andExpect(status().isOk()).andExpect(content().string(containsString("10000")));
        org.junit.jupiter.api.Assertions.assertEquals(1,p.getStock());
        var pedido = pedidos.findAllByOrderByIdDesc().get(0);
        mockMvc.perform(get("/pedidos").with(user("admin").roles("ADMIN")).sessionAttr("usuarioLogueado","admin"))
            .andExpect(status().isOk()).andExpect(content().string(containsString("Cliente Demo")))
            .andExpect(content().string(containsString("Iniciar preparación")));
        mockMvc.perform(post("/pedidos/"+pedido.id).with(csrf()).with(user("admin").roles("ADMIN"))
                .sessionAttr("usuarioLogueado","admin").param("estado","CANCELADO"))
            .andExpect(redirectedUrl("/pedidos"));
        org.junit.jupiter.api.Assertions.assertEquals(3,p.getStock());
        org.junit.jupiter.api.Assertions.assertThrows(IllegalStateException.class, () ->
                servicio.cambiar(pedido.id,com.helamiel.helamiel.model.Pedido.Estado.CANCELADO));
        org.junit.jupiter.api.Assertions.assertEquals(3,p.getStock());
    }

    @Test @Transactional
    void noAceptaStockInsuficiente() throws Exception {
        var p=helado();
        mockMvc.perform(post("/tienda/pedidos").with(csrf()).contentType("application/json").content(compra(p,4)))
            .andExpect(status().isConflict());
        org.junit.jupiter.api.Assertions.assertEquals(3,p.getStock());
    }

    @Test @Transactional
    void entregaMantieneDescuento() throws Exception {
        var p=helado();
        mockMvc.perform(post("/tienda/pedidos").with(csrf()).contentType("application/json").content(compra(p,1)))
            .andExpect(status().isOk());
        var pedido=pedidos.findAllByOrderByIdDesc().get(0);
        for (int n=0;n<3;n++) servicio.cambiar(pedido.id,pedido.getSiguiente());
        org.junit.jupiter.api.Assertions.assertEquals("ENTREGADO",pedido.estado.name());
        org.junit.jupiter.api.Assertions.assertEquals(2,p.getStock());
    }
    @Test
    void dosComprasSobreLaUltimaUnidad() throws Exception {
        var producto = helado();
        producto.setStock(1);
        productoRepository.saveAndFlush(producto);
        var pool = java.util.concurrent.Executors.newFixedThreadPool(2);
        var inicio = new java.util.concurrent.CyclicBarrier(2);
        java.util.concurrent.Callable<Integer> orden = () -> {
            inicio.await(5,java.util.concurrent.TimeUnit.SECONDS);
            return mockMvc.perform(post("/tienda/pedidos").with(csrf()).contentType("application/json")
                    .content(compra(producto,1))).andReturn().getResponse().getStatus();
        };
        try {
            var primero = pool.submit(orden);
            var segundo = pool.submit(orden);
            org.junit.jupiter.api.Assertions.assertEquals(java.util.Set.of(200,409),
                    java.util.Set.of(primero.get(),segundo.get()));
            org.junit.jupiter.api.Assertions.assertEquals(0,productoRepository.findById(producto.getId()).orElseThrow().getStock());
        } finally {
            pool.shutdownNow();
            pedidos.findAll().stream().filter(p -> p.lineas.stream()
                    .anyMatch(l -> l.productoId.equals(producto.getId()))).forEach(pedidos::delete);
            productoRepository.deleteById(producto.getId());
        }
    }
    @Test @Transactional
    void seguimientoPublicoYAvisos() throws Exception {
        var producto = helado();
        mockMvc.perform(post("/tienda/pedidos").with(csrf()).contentType("application/json").content(compra(producto,1)))
                .andExpect(status().isOk());
        var pedido = pedidos.findAllByOrderByIdDesc().get(0);
        mockMvc.perform(get("/seguimiento").param("numero",pedido.getNumero().toString()))
                .andExpect(status().isOk()).andExpect(content().string(containsString("Consultar")));
        mockMvc.perform(get("/seguimiento/estado").param("numero",pedido.getNumero().toString()))
                .andExpect(status().isOk())
                .andExpect(content().json("{\"numero\":"+pedido.getNumero()+",\"estado\":\"PENDIENTE\"}",org.springframework.test.json.JsonCompareMode.STRICT));
        mockMvc.perform(get("/pedidos/pendientes").with(user("admin").roles("ADMIN")).sessionAttr("usuarioLogueado","admin"))
                .andExpect(status().isOk()).andExpect(content().string(containsString(pedido.id.toString())));
        servicio.cambiar(pedido.id, pedido.getSiguiente());
        mockMvc.perform(get("/seguimiento/estado").param("numero",pedido.getNumero().toString()))
                .andExpect(content().string(containsString("PREPARANDO")));
        mockMvc.perform(get("/seguimiento/estado").param("numero","99999999999")).andExpect(status().isNotFound());
    }
    @Test @Transactional
    void pasarelaRechazaApruebaYRevierteSinDuplicar() throws Exception {
        var producto = helado();
        var sesion = new org.springframework.mock.web.MockHttpSession();
        var inicio = mockMvc.perform(post("/tienda/pago/iniciar").session(sesion).with(csrf())
                        .contentType("application/json").content(compra(producto,2)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        var respuesta = new com.fasterxml.jackson.databind.ObjectMapper().readTree(inicio);
        org.junit.jupiter.api.Assertions.assertEquals(10000, respuesta.get("total").asInt());
        var token = respuesta.get("token").asText();
        String pago = "{\"token\":\""+token+"\",\"tarjeta\":\"DEMO_VISA\"}";
        long cantidad = pedidos.count();
        mockMvc.perform(post("/tienda/pago/confirmar").session(sesion).with(csrf()).contentType("application/json")
                .content(pago.replace("DEMO_VISA","DEMO_RECHAZADA"))).andExpect(status().isPaymentRequired());
        org.junit.jupiter.api.Assertions.assertEquals(3,producto.getStock());
        org.junit.jupiter.api.Assertions.assertEquals(cantidad,pedidos.count());
        for(int i=0;i<2;i++) {
            mockMvc.perform(post("/tienda/pago/confirmar").session(sesion).with(csrf())
                    .contentType("application/json").content(pago)).andExpect(status().isOk())
                    .andExpect(content().string(containsString(token)));
        }
        org.junit.jupiter.api.Assertions.assertEquals(1,producto.getStock());
        org.junit.jupiter.api.Assertions.assertEquals(cantidad+1,pedidos.count());
        var p = pedidos.findAllByOrderByIdDesc().get(0);
        org.junit.jupiter.api.Assertions.assertEquals("Aprobado · prueba",p.getPago());
        org.junit.jupiter.api.Assertions.assertNotEquals(p.id,p.getNumero());
        servicio.cambiar(p.id,com.helamiel.helamiel.model.Pedido.Estado.CANCELADO);
        org.junit.jupiter.api.Assertions.assertEquals("Reversado · prueba",p.getPago());
        org.junit.jupiter.api.Assertions.assertEquals(3,producto.getStock());
    }

    @Test @Transactional
    void cotizacionNoReservaStock() throws Exception {
        var producto=helado();
        var sesion=new org.springframework.mock.web.MockHttpSession();
        var inicio=mockMvc.perform(post("/tienda/pago/iniciar").session(sesion).with(csrf())
                .contentType("application/json").content(compra(producto,2)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String token=new com.fasterxml.jackson.databind.ObjectMapper().readTree(inicio).get("token").asText();
        producto.setStock(1);
        productoRepository.saveAndFlush(producto);
        mockMvc.perform(post("/tienda/pago/confirmar").session(sesion).with(csrf()).contentType("application/json")
                .content("{\"token\":\""+token+"\",\"tarjeta\":\"DEMO_VISA\"}")).andExpect(status().isConflict());
        org.junit.jupiter.api.Assertions.assertEquals(1,producto.getStock());
    }
    @Test @Transactional
    void facturaYReporteAlCobrar() throws Exception {
        var sesion = new org.springframework.mock.web.MockHttpSession();
        var producto = helado();
        mockMvc.perform(post("/tienda/pedidos").session(sesion).with(csrf()).contentType("application/json")
                .content(compra(producto,2))).andExpect(status().isOk());
        var pedido = pedidos.findAllByOrderByIdDesc().get(0);
        var factura = mockMvc.perform(get("/tienda/factura/"+pedido.getNumero()).session(sesion))
                .andExpect(status().isOk()).andExpect(content().contentType("application/pdf"))
                .andReturn().getResponse().getContentAsByteArray();
        org.junit.jupiter.api.Assertions.assertTrue(new String(factura,0,5,java.nio.charset.StandardCharsets.US_ASCII).equals("%PDF-"));
        var fecha = pedido.fecha.toLocalDate();
        var ventas = new com.helamiel.helamiel.service.VentasService(pedidos);
        org.junit.jupiter.api.Assertions.assertEquals(0,ventas.informe(fecha).dia().unidades());
        for(int i=0;i<3;i++) servicio.cambiar(pedido.id,pedido.getSiguiente());
        pedidos.flush();
        org.junit.jupiter.api.Assertions.assertEquals(2,ventas.informe(fecha).dia().unidades());
        org.junit.jupiter.api.Assertions.assertEquals(0,ventas.informe(fecha).mes().total().compareTo(new BigDecimal("10000")));
        mockMvc.perform(get("/ventas").with(user("admin").roles("ADMIN")).sessionAttr("usuarioLogueado","admin"))
                .andExpect(status().isOk()).andExpect(content().string(containsString("10.000,00")));
        mockMvc.perform(get("/ventas/reporte.pdf").param("fecha",fecha.toString()).param("mensual","true")
                .with(user("admin").roles("ADMIN")).sessionAttr("usuarioLogueado","admin"))
                .andExpect(status().isOk()).andExpect(content().contentType("application/pdf"));
        mockMvc.perform(get("/ventas/reporte.csv").param("fecha",fecha.toString()).with(user("admin").roles("ADMIN"))
                .sessionAttr("usuarioLogueado","admin")).andExpect(status().isOk())
                .andExpect(content().string(containsString("10000")));
    }

    @Test @Transactional
    void ventasPorFechaYCancelacion() {
        var producto=helado();
        var fecha=java.time.LocalDate.of(2026,2,2);
        for(int i=0;i<4;i++) {
            var p = new com.helamiel.helamiel.model.Pedido();
            p.operacion=java.util.UUID.randomUUID().toString();
            p.referencia=java.util.UUID.randomUUID().toString();
            p.fechaPago=fecha.atStartOfDay().minusDays(i==3 ? 0 : i);
            p.total=new BigDecimal("5000");
            p.lineas.add(new com.helamiel.helamiel.model.Pedido.Linea(producto,1));
            if(i==3) p.estado=com.helamiel.helamiel.model.Pedido.Estado.CANCELADO;
            pedidos.saveAndFlush(p);
        }
        var informe = new com.helamiel.helamiel.service.VentasService(pedidos).informe(fecha);
        org.junit.jupiter.api.Assertions.assertEquals(1,informe.dia().pedidos().size());
        org.junit.jupiter.api.Assertions.assertEquals(2,informe.mes().pedidos().size());
    }
}