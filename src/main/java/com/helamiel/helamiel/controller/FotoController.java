package com.helamiel.helamiel.controller;

import com.helamiel.helamiel.repository.FotoRepository;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

@RestController
public class FotoController {
    private final FotoRepository fotos;

    public FotoController(FotoRepository fotos) { this.fotos = fotos; }

    @GetMapping({"/img/productos/{id}", "/productos/foto/{id}"})
    public ResponseEntity<byte[]> ver(@PathVariable Long id, jakarta.servlet.http.HttpServletRequest request) {
        var foto = request.getServletPath().startsWith("/productos/")
                ? fotos.findById(id) : fotos.findByIdAndProductoEstadoTrue(id);
        return foto.map(f -> ResponseEntity.ok().cacheControl(CacheControl.noCache().cachePrivate())
                        .contentType(MediaType.IMAGE_JPEG).body(f.getJpeg()))
                .orElseGet(() -> ResponseEntity.status(302).location(java.net.URI.create("/img/copa.svg")).build());
    }
}
