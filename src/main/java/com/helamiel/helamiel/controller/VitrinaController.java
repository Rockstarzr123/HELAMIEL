package com.helamiel.helamiel.controller;

import com.helamiel.helamiel.service.ProductoService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class VitrinaController {

    private final ProductoService productoService;

    public VitrinaController(ProductoService productoService) {
        this.productoService = productoService;
    }

    @GetMapping("/vitrina")
    public String mostrarVitrina(Model model) {
        model.addAttribute("productos", productoService.getAllProductos());
        return "vitrina";
    }
}
