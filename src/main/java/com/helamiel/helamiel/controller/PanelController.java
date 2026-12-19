package com.helamiel.helamiel.controller;

import com.helamiel.helamiel.model.Producto;
import com.helamiel.helamiel.service.ProductoService;
import com.helamiel.helamiel.service.RutaService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.List;

@Controller
public class PanelController {

    private final ProductoService productoService;
    private final RutaService rutaService;

    public PanelController(ProductoService productoService, RutaService rutaService) {
        this.productoService = productoService;
        this.rutaService = rutaService;
    }

    @GetMapping("/panel")
    public String mostrarResumen(Model model) {
        List<Producto> productos = productoService.listarProductos();
        long productosActivos = productos.stream().filter(Producto::isEstado).count();

        model.addAttribute("totalProductos", productos.size());
        model.addAttribute("productosActivos", productosActivos);
        model.addAttribute("productosInactivos", productos.size() - productosActivos);
        model.addAttribute("totalCategorias", productoService.listarCategorias().size());
        model.addAttribute("totalRutas", rutaService.listar().size());
        model.addAttribute("productosRecientes", productos.stream().limit(5).toList());

        return "panel";
    }
}
