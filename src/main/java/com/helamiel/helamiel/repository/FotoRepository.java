package com.helamiel.helamiel.repository;

import com.helamiel.helamiel.model.FotoProducto;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FotoRepository extends JpaRepository<FotoProducto, Long> {
    java.util.Optional<FotoProducto> findByIdAndProductoEstadoTrue(Long id);
}
