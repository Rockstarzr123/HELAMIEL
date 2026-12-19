package com.helamiel.helamiel.controller;

import com.helamiel.helamiel.model.Pedido;
import com.helamiel.helamiel.repository.PedidoRepository;
import com.helamiel.helamiel.service.PedidoService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.util.Map;

@Controller
public class PedidoController {
    private final PedidoService servicio;
    private final PedidoRepository pedidos;

    public PedidoController(PedidoService servicio, PedidoRepository pedidos) {
        this.servicio = servicio;
        this.pedidos = pedidos;
    }

    @PostMapping("/tienda/pedidos")
    @ResponseBody
    public ResponseEntity<?> comprar(@Valid @RequestBody PedidoService.Compra compra, BindingResult errores) {
        if (errores.hasErrors()) return ResponseEntity.badRequest().body(Map.of("error","Revisa el nombre, teléfono y cantidades."));
        try {
            var p = servicio.crear(compra);
            return ResponseEntity.ok(Map.of("numero",p.id,"total",p.total));
        } catch (IllegalStateException e) {
            return ResponseEntity.status(409).body(Map.of("error",e.getMessage()));
        } catch (org.springframework.dao.DataIntegrityViolationException e) {
            var p = pedidos.findByReferencia(compra.referencia().toString()).orElseThrow(() -> e);
            return ResponseEntity.ok(Map.of("numero",p.id,"total",p.total));
        }
    }

    @GetMapping("/seguimiento")
    public String seguimiento(@RequestParam(defaultValue="") String numero, Model model) {
        model.addAttribute("numero", numero);
        return "seguimiento";
    }

    @GetMapping("/seguimiento/estado")
    @ResponseBody
    public ResponseEntity<?> estado(@RequestParam Long numero) {
        return pedidos.consultarEstado(numero)
                .map(estado -> ResponseEntity.ok().cacheControl(org.springframework.http.CacheControl.noStore())
                        .body(Map.of("numero", numero, "estado", estado)))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/pedidos/pendientes")
    @ResponseBody
    public java.util.List<Long> pendientes() {
        return pedidos.numerosPorEstado(Pedido.Estado.PENDIENTE);
    }

    @GetMapping("/pedidos")
    public String listar(Model model) {
        model.addAttribute("pedidos",pedidos.findAllByOrderByIdDesc());
        return "pedidos";
    }

    @PostMapping("/pedidos/{id}")
    public String cambiar(@PathVariable Long id, @RequestParam Pedido.Estado estado, RedirectAttributes flash) {
        try {
            servicio.cambiar(id,estado);
            flash.addFlashAttribute("aviso","Pedido #" + id + " · " + estado +
                    (estado == Pedido.Estado.CANCELADO ? " · Existencias devueltas." : ""));
        } catch (IllegalStateException e) { flash.addFlashAttribute("aviso",e.getMessage()); }
        return "redirect:/pedidos";
    }
}
