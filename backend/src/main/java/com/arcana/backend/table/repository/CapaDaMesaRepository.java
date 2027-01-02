package com.arcana.backend.table.repository;

import com.arcana.backend.table.model.CapaDaMesa;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

public interface CapaDaMesaRepository extends JpaRepository<CapaDaMesa, Long> {

    interface AtualizacaoDeCapa {
        Long getMesaId();

        LocalDateTime getAtualizadaEm();
    }

    @Query("select c.mesaId as mesaId, c.atualizadaEm as atualizadaEm from CapaDaMesa c where c.mesaId in :mesaIds")
    List<AtualizacaoDeCapa> buscarAtualizacoes(@Param("mesaIds") Collection<Long> mesaIds);
}
