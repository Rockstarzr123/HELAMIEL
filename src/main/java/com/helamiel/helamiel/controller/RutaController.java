package com.helamiel.helamiel.controller;

import com.helamiel.helamiel.model.Ruta;
import com.helamiel.helamiel.service.RutaService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class RutaController {

    private final RutaService service;

    public RutaController(RutaService service) {
        this.service = service;
    }

    @GetMapping("/")
    public String inicio(Model model) {

        model.addAttribute("rutas", service.listar());
        if (!model.containsAttribute("ruta")) {
            model.addAttribute("ruta", new Ruta());
        }

        return "index";
    }

    @PostMapping("/guardar")
    public String guardar(
            @Valid @ModelAttribute("ruta") Ruta ruta,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            model.addAttribute("ruta", ruta);
            model.addAttribute("rutas", service.listar());
            model.addAttribute("mensajeError", "Revisa los datos de la ruta.");
            return "index";
        }

        service.guardar(ruta);
        redirectAttributes.addFlashAttribute("mensajeExito", "La ruta se guardó correctamente.");

        return "redirect:/";
    }

}