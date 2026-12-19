package com.helamiel.helamiel.model;

import jakarta.persistence.*;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

@Entity
@Table(name = "fotos_producto")
public class FotoProducto {
    @Id
    private Long id;

    @MapsId
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_producto")
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Producto producto;

    @Column(nullable = false, length = 2000000)
    private byte[] jpeg;

    protected FotoProducto() {}

    public FotoProducto(Producto producto) {
        this.producto = producto;
    }

    public void reemplazar(byte[] datos) { jpeg = datos; }
    public byte[] getJpeg() { return jpeg; }
}
