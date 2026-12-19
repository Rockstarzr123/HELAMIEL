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
    public ResponseEntity<?> comprar(@Valid @RequestBody PedidoService.Compra compra, BindingResult errores, jakarta.servlet.http.HttpSession sesion) {
        if (errores.hasErrors()) return ResponseEntity.badRequest().body(Map.of("error","Revisa el nombre, teléfono y cantidades."));
        return registrar(compra,null,sesion);
    }

    private static final String INTENTO = "helamiel.intento";
    private record Intento(java.util.UUID token, PedidoService.Compra compra, long vence) {}
    public record Autorizacion(@jakarta.validation.constraints.NotNull java.util.UUID token,
                               @jakarta.validation.constraints.NotNull Tarjeta tarjeta) {}
    public enum Tarjeta { DEMO_VISA, DEMO_RECHAZADA }

    @PostMapping("/tienda/pago/iniciar")
    @ResponseBody
    public ResponseEntity<?> iniciar(@Valid @RequestBody PedidoService.Compra compra, BindingResult errores,
                                     jakarta.servlet.http.HttpSession sesion) {
        if (errores.hasErrors()) return ResponseEntity.badRequest().body(Map.of("error","Revisa los datos del pedido."));
        try {
            var previo = pedidos.findByReferencia(compra.referencia().toString());
            if (previo.isPresent()) return recibo(previo.get(),sesion);
            var total = servicio.cotizar(compra);
            var intento = new Intento(java.util.UUID.randomUUID(), compra, System.currentTimeMillis()+300000);
            sesion.setAttribute(INTENTO, intento);
            return ResponseEntity.ok(Map.of("token",intento.token(),"total",total));
        } catch (IllegalStateException ex) {
            return ResponseEntity.status(409).body(Map.of("error",ex.getMessage()));
        }
    }

    @PostMapping("/tienda/pago/confirmar")
    @ResponseBody
    public ResponseEntity<?> confirmar(@Valid @RequestBody Autorizacion autorizacion, BindingResult errores,
                                       jakarta.servlet.http.HttpSession sesion) {
        if (errores.hasErrors() || !(sesion.getAttribute(INTENTO) instanceof Intento intento)
                || !intento.token().equals(autorizacion.token()) || intento.vence() <= System.currentTimeMillis())
            return ResponseEntity.status(409).body(Map.of("error","La operación venció. Vuelve al carrito para iniciar otra."));
        var previo = pedidos.findByReferencia(intento.compra().referencia().toString());
        if (previo.isPresent()) return recibo(previo.get(),sesion);
        if (autorizacion.tarjeta() == Tarjeta.DEMO_RECHAZADA)
            return ResponseEntity.status(402).body(Map.of("error","Pago de prueba rechazado. Elige la tarjeta aprobada o vuelve al carrito."));
        return registrar(intento.compra(), intento.token().toString(),sesion);
    }

    private ResponseEntity<?> recibo(Pedido p, jakarta.servlet.http.HttpSession sesion) {
        sesion.setAttribute("factura." + p.getNumero(), p.id);
        return ResponseEntity.ok(Map.of("numero",p.getNumero(),"total",p.total,"pago",p.getPago(),
                "operacion",p.operacion == null ? "" : p.operacion));
    }

    private ResponseEntity<?> registrar(PedidoService.Compra compra, String operacion, jakarta.servlet.http.HttpSession sesion) {
        try {
            return recibo(servicio.registrar(compra,operacion),sesion);
        } catch (IllegalStateException e) {
            return ResponseEntity.status(409).body(Map.of("error",e.getMessage()));
        } catch (org.springframework.dao.DataIntegrityViolationException e) {
            return recibo(pedidos.findByReferencia(compra.referencia().toString()).orElseThrow(() -> e),sesion);
        }
    }

    @GetMapping("/seguimiento")
    public String seguimiento(@RequestParam(defaultValue="") String numero, Model model, jakarta.servlet.http.HttpSession sesion) {
        String codigo = numero.strip().replaceFirst("^#","").strip();
        if (codigo.matches("[0-9]{1,19}") && sesion.getAttribute("factura."+codigo) != null)
            model.addAttribute("factura", codigo);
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
