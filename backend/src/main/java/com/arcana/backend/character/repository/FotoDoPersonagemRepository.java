package com.arcana.backend.character.repository;

import com.arcana.backend.character.model.FotoDoPersonagem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

public interface FotoDoPersonagemRepository extends JpaRepository<FotoDoPersonagem, Long> {

    interface AtualizacaoDeFoto {
        Long getPersonagemId();

        LocalDateTime getAtualizadaEm();
    }

    @Query("select f.personagemId as personagemId, f.atualizadaEm as atualizadaEm from FotoDoPersonagem f where f.personagemId in :personagemIds")
    List<AtualizacaoDeFoto> buscarAtualizacoes(@Param("personagemIds") Collection<Long> personagemIds);
}
