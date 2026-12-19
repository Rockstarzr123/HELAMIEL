package com.helamiel.helamiel.controller;

import com.helamiel.helamiel.repository.PedidoRepository;
import com.helamiel.helamiel.service.DocumentoVentas;
import com.helamiel.helamiel.service.VentasService;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.*;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import java.time.*;

@Controller
public class VentasController {
    private final VentasService ventas;
    private final PedidoRepository pedidos;

    public VentasController(VentasService ventas,PedidoRepository pedidos) {
        this.ventas=ventas;
        this.pedidos=pedidos;
    }

    private ResponseEntity<byte[]> descargar(String nombre, byte[] archivo) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .header(HttpHeaders.CONTENT_DISPOSITION,ContentDisposition.attachment().filename(nombre).build().toString())
                .contentType(nombre.endsWith(".pdf") ? MediaType.APPLICATION_PDF : MediaType.parseMediaType("text/csv;charset=UTF-8"))
                .body(archivo);
    }

    @GetMapping("/tienda/factura/{numero}")
    public ResponseEntity<byte[]> factura(@PathVariable Long numero, HttpSession sesion) {
        if (!(sesion.getAttribute("factura."+numero) instanceof Long id)) return ResponseEntity.notFound().build();
        return copia(id);
    }

    @GetMapping("/ventas/facturas/{id}")
    public ResponseEntity<byte[]> copia(@PathVariable Long id) {
        return pedidos.findById(id).map(p -> descargar("Helamiel-factura-"+p.getNumero()+".pdf", DocumentoVentas.factura(p)))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/ventas")
    public String pagina(@RequestParam(required=false) LocalDate fecha, @RequestParam(defaultValue="false") boolean mensual, Model model) {
        LocalDate hoy=LocalDate.now(VentasService.ZONA);
        var informe=ventas.informe(fecha == null ? hoy : fecha);
        model.addAttribute("informe",informe);
        model.addAttribute("hoy",hoy);
        model.addAttribute("mensual",mensual);
        model.addAttribute("resumen",informe.periodo(mensual));
        return "ventas";
    }

    @GetMapping("/ventas/reporte.{formato:pdf|csv}")
    public ResponseEntity<byte[]> reporte(@PathVariable String formato,@RequestParam LocalDate fecha,
                                          @RequestParam(defaultValue="false") boolean mensual) {
        var informe=ventas.informe(fecha);
        String periodo=mensual ? YearMonth.from(fecha).toString() : fecha.toString();
        return descargar("Helamiel-ventas-"+periodo+"."+formato,formato.equals("pdf")
                ? DocumentoVentas.reporte(informe,mensual) : DocumentoVentas.csv(informe.periodo(mensual)));
    }
}
