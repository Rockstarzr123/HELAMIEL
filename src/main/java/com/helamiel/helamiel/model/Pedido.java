package com.helamiel.helamiel.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "pedidos")
public class Pedido {
    public enum Estado { PENDIENTE, PREPARANDO, LISTO, ENTREGADO, CANCELADO }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;
    @Column(nullable=false, unique=true, length=36)
    public String referencia;
    @Column(unique=true)
    public Long numeroPublico;
    @Column(length=36,unique=true)
    public String operacion;

    public Long getNumero() { return numeroPublico == null ? id : numeroPublico; }

    public String getPago() {
        if (operacion != null) return estado == Estado.CANCELADO ? "Reversado · prueba" : "Aprobado · prueba";
        return switch (estado) {
            case CANCELADO -> "Sin cobro";
            case ENTREGADO -> "Recibido · prueba";
            default -> "Pago al recibir";
        };
    }
    public LocalDateTime fecha = LocalDateTime.now(ZoneId.of("America/Bogota"));
    public LocalDateTime fechaPago;
    public LocalDateTime getFechaVenta() { return fechaPago == null ? fecha : fechaPago; }
    public String cliente;
    public String telefono;
    public String direccion;
    @Enumerated(EnumType.STRING)
    public Estado estado = Estado.PENDIENTE;
    @Column(precision=16,scale=2)
    public BigDecimal total = BigDecimal.ZERO;

    @ElementCollection(fetch=FetchType.EAGER)
    @CollectionTable(name="detalle_pedido",joinColumns=@JoinColumn(name="pedido_id"))
    @OrderBy("productoId ASC")
    public List<Linea> lineas = new ArrayList<>();

    @Embeddable
    public static class Linea {
        public Long productoId;
        public String nombre;
        public int cantidad;
        @Column(precision=10,scale=2)
        public BigDecimal precio;

        protected Linea() {}
        public Linea(Producto producto, int cantidad) {
            this.productoId = producto.getId();
            this.nombre = producto.getNombre();
            this.precio = producto.getPrecio();
            this.cantidad = cantidad;
        }
    }

    public Estado getSiguiente() {
        return switch (estado) {
            case PENDIENTE -> Estado.PREPARANDO;
            case PREPARANDO -> Estado.LISTO;
            case LISTO -> Estado.ENTREGADO;
            default -> null;
        };
    }
}
