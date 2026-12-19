package com.helamiel.helamiel.service;

import com.helamiel.helamiel.model.*;
import com.helamiel.helamiel.repository.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.util.*;

@Service
public class PedidoService {
    public record Item(@NotNull @Positive Long id, @Min(1) @Max(99) int cantidad,
                       @NotNull @Positive BigDecimal precio) {}
    public record Compra(@NotNull UUID referencia, @NotBlank @Size(max=80) String cliente,
                         @NotNull @Pattern(regexp="[0-9]{7,15}") String telefono,
                         boolean domicilio, @Size(max=180) String direccion,
                         @NotEmpty @Size(max=50) List<@NotNull @Valid Item> items) {}

    private final PedidoRepository pedidos;
    private final ProductoRepository productos;

    public PedidoService(PedidoRepository pedidos, ProductoRepository productos) {
        this.pedidos = pedidos;
        this.productos = productos;
    }

    private Producto bloquear(long id) {
        return productos.bloquear(id).orElseThrow(() ->
                new IllegalStateException("El producto ya no está en el catálogo. Actualiza la página."));
    }

    @Transactional
    public Pedido crear(Compra compra) {
        String clave = compra.referencia().toString();
        var anterior = pedidos.findByReferencia(clave);
        if (anterior.isPresent()) return anterior.get();
        var pedido = new Pedido();
        pedido.referencia = clave;
        pedido.cliente = compra.cliente().strip();
        pedido.telefono = compra.telefono();
        if (compra.domicilio()) {
            if (compra.direccion() == null || compra.direccion().strip().length() < 5)
                throw new IllegalStateException("Completa la dirección de entrega.");
            pedido.direccion = compra.direccion().strip();
        }
        // Bloquear siempre en el mismo orden, también al devolver existencias.
        var items = new TreeMap<Long,Item>();
        for (var item : compra.items()) {
            if (items.put(item.id(),item) != null) throw new IllegalStateException("Producto repetido.");
        }
        for (Item item : items.values()) {
            Producto p = bloquear(item.id());
            if (!p.isEstado() || p.getStock() < item.cantidad())
                throw new IllegalStateException("No hay suficientes unidades de " + p.getNombre() + ". Actualiza la página.");
            if (p.getPrecio().compareTo(item.precio()) != 0)
                throw new IllegalStateException("El precio cambió. Actualiza la página y revisa el total.");
            p.setStock(p.getStock() - item.cantidad());
            pedido.lineas.add(new Pedido.Linea(p,item.cantidad()));
            pedido.total = pedido.total.add(p.getPrecio().multiply(BigDecimal.valueOf(item.cantidad())));
        }
        return pedidos.saveAndFlush(pedido);
    }

    @Transactional
    public void cambiar(Long id, Pedido.Estado destino) {
        Pedido p = pedidos.bloquear(id).orElseThrow(() -> new IllegalStateException("Pedido inexistente."));
        if (p.getSiguiente() == null || (destino != Pedido.Estado.CANCELADO && destino != p.getSiguiente()))
            throw new IllegalStateException("El pedido ya cambió de estado. Revisa la lista.");
        if (destino == Pedido.Estado.CANCELADO) {
            for (var linea : p.lineas) {
                var producto = bloquear(linea.productoId);
                producto.setStock(Math.addExact(producto.getStock(),linea.cantidad));
            }
        }
        p.estado = destino;
    }
}
