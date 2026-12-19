package com.helamiel.helamiel.controller;

import com.helamiel.helamiel.dto.ProductoDTO;
import com.helamiel.helamiel.model.Producto;
import com.helamiel.helamiel.service.ProductoService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/productos")
public class ProductoController {

    private static final String VISTA_LISTADO = "productos/listar";
    private final ProductoService productoService;

    public ProductoController(ProductoService productoService) {
        this.productoService = productoService;
    }

    @GetMapping
    public String listar(
            @RequestParam(required = false) String texto,
            @RequestParam(required = false) String categoria,
            @RequestParam(required = false) Boolean estado,
            Model model) {

        List<Producto> productos;

        if (texto != null && !texto.isBlank()) {
            productos = productoService.buscarPorTexto(texto);
        } else if ((categoria != null && !categoria.isBlank()) || estado != null) {
            productos = productoService.filtrarProductos(categoria, estado);
        } else {
            productos = productoService.listarProductos();
        }

        model.addAttribute("productos", productos);
        model.addAttribute("categorias", productoService.listarCategorias());
        model.addAttribute("totalProductos", productos.size());
        model.addAttribute("texto", texto);
        model.addAttribute("categoriaSeleccionada", categoria);
        model.addAttribute("estadoSeleccionado", estado);

        if (!model.containsAttribute("productoDTO")) {
            model.addAttribute("productoDTO", new ProductoDTO());
        }

        return VISTA_LISTADO;
    }

    @PostMapping("/foto/{id}")
    public String cambiarFoto(@PathVariable Long id,
            @RequestParam("imagen") org.springframework.web.multipart.MultipartFile imagen,
            RedirectAttributes redirect) {
        try {
            var jpeg = com.helamiel.helamiel.service.ImagenProducto.procesar(imagen);
            if (jpeg == null) throw new java.io.IOException();
            productoService.actualizarFoto(id, jpeg);
            redirect.addFlashAttribute("mensajeExito", "Foto actualizada.");
        } catch (java.io.IOException | IllegalArgumentException ex) {
            redirect.addFlashAttribute("mensajeError", "Selecciona una foto JPG o PNG de hasta 5 MB y 20 megapíxeles.");
        }
        return "redirect:/productos";
    }

    @PostMapping("/guardar")
    public String guardar(
            @Valid @ModelAttribute("productoDTO") ProductoDTO productoDTO,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes) {

        try {
            if (!bindingResult.hasErrors()) productoDTO.prepararImagen();
        } catch (java.io.IOException | IllegalArgumentException ex) {
            bindingResult.reject("imagen", "Selecciona una foto JPG o PNG de hasta 5 MB y 20 megapíxeles.");
        }
        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("org.springframework.validation.BindingResult.productoDTO",
                    bindingResult);
            redirectAttributes.addFlashAttribute("productoDTO", productoDTO);
            redirectAttributes.addFlashAttribute("abrirModal", "registrar");
            redirectAttributes.addFlashAttribute("mensajeError", bindingResult.hasGlobalErrors()
                    ? bindingResult.getGlobalError().getDefaultMessage() : "Revisa los datos del formulario.");
            return "redirect:/productos";
        }

        productoService.guardarProducto(productoDTO);
        redirectAttributes.addFlashAttribute("mensajeExito",
                "Producto \"" + productoDTO.getNombre() + "\" registrado correctamente.");

        return "redirect:/productos";
    }

    @PostMapping("/editar/{idProducto}")
    public String editar(
            @PathVariable Long idProducto,
            @Valid @ModelAttribute("productoDTO") ProductoDTO productoDTO,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes) {

        try {
            if (!bindingResult.hasErrors()) productoDTO.prepararImagen();
        } catch (java.io.IOException | IllegalArgumentException ex) {
            bindingResult.reject("imagen", "Selecciona una foto JPG o PNG de hasta 5 MB y 20 megapíxeles.");
        }
        if (bindingResult.hasErrors()) {
            productoDTO.setId(idProducto); // Ajustado a setId en lugar de setIdProducto
            redirectAttributes.addFlashAttribute("org.springframework.validation.BindingResult.productoDTO",
                    bindingResult);
            redirectAttributes.addFlashAttribute("productoDTO", productoDTO);
            redirectAttributes.addFlashAttribute("abrirModal", "editar-" + idProducto);
            redirectAttributes.addFlashAttribute("mensajeError", bindingResult.hasGlobalErrors()
                    ? bindingResult.getGlobalError().getDefaultMessage() : "Revisa los datos del formulario.");
            return "redirect:/productos";
        }

        try {
            productoService.editarProducto(idProducto, productoDTO);
        } catch (java.util.ConcurrentModificationException ex) {
            redirectAttributes.addFlashAttribute("mensajeError", ex.getMessage());
            return "redirect:/productos";
        }
        redirectAttributes.addFlashAttribute("mensajeExito",
                "Producto \"" + productoDTO.getNombre() + "\" actualizado correctamente.");

        return "redirect:/productos";
    }

    @PostMapping("/eliminar/{idProducto}")
    public String eliminar(@PathVariable int idProducto, RedirectAttributes redirectAttributes) {
        Producto producto = productoService.buscarProducto(idProducto);
        if (!productoService.eliminarSiDisponible(idProducto)) {
            redirectAttributes.addFlashAttribute("mensajeError","Este producto tiene pedidos abiertos. Puedes desactivarlo hasta completarlos.");
            return "redirect:/productos";
        }

        redirectAttributes.addFlashAttribute("mensajeExito",
                "Producto \"" + producto.getNombre() + "\" eliminado correctamente.");

        return "redirect:/productos";
    }
}