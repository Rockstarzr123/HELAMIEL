package com.helamiel.helamiel.repository;

import com.helamiel.helamiel.model.Pedido;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import java.util.*;

public interface PedidoRepository extends JpaRepository<Pedido,Long> {
    Optional<Pedido> findByReferencia(String referencia);
    List<Pedido> findAllByOrderByIdDesc();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Pedido p where p.id = :id")
    Optional<Pedido> bloquear(Long id);

    @Query("select count(p) from Pedido p join p.lineas l where l.productoId=:id and p.estado in :estados")
    long pendientes(Long id, Collection<Pedido.Estado> estados);
}
