package com.arcana.backend.support.repository;

import com.arcana.backend.support.model.DenunciaDeCapa;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;

public interface DenunciaDeCapaRepository extends JpaRepository<DenunciaDeCapa, Long> {

    boolean existsByMesaIdAndDenuncianteIdAndCapaAtualizadaEm(Long mesaId, Long denuncianteId,
                                                              LocalDateTime capaAtualizadaEm);
}
