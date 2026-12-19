package com.helamiel.helamiel.repository;

import com.helamiel.helamiel.model.Pedido;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import java.util.*;

public interface PedidoRepository extends JpaRepository<Pedido,Long> {
    @Query("select p.estado from Pedido p where p.numeroPublico=:id or (p.numeroPublico is null and p.id=:id)")
    Optional<Pedido.Estado> consultarEstado(Long id);

    @Query("select p.id from Pedido p where p.estado=:estado order by p.id desc")
    List<Long> numerosPorEstado(Pedido.Estado estado);

    @Query("""
        select distinct p from Pedido p left join fetch p.lineas
        where p.estado <> CANCELADO
          and (p.operacion is not null or p.estado = ENTREGADO)
          and coalesce(p.fechaPago,p.fecha) >= :inicio and coalesce(p.fechaPago,p.fecha) < :fin
        """)
    List<Pedido> ventas(java.time.LocalDateTime inicio, java.time.LocalDateTime fin);

    Optional<Pedido> findByReferencia(String referencia);
    List<Pedido> findAllByOrderByIdDesc();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Pedido p where p.id = :id")
    Optional<Pedido> bloquear(Long id);

    @Query("select count(p) from Pedido p join p.lineas l where l.productoId=:id and p.estado in :estados")
    long pendientes(Long id, Collection<Pedido.Estado> estados);
}
