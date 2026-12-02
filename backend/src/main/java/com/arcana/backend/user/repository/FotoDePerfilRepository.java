package com.arcana.backend.user.repository;

import com.arcana.backend.user.model.FotoDePerfil;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

public interface FotoDePerfilRepository extends JpaRepository<FotoDePerfil, Long> {

    interface AtualizacaoDeFoto {
        Long getUsuarioId();

        LocalDateTime getAtualizadaEm();
    }

    @Query("select f.usuarioId as usuarioId, f.atualizadaEm as atualizadaEm from FotoDePerfil f where f.usuarioId in :usuarioIds")
    List<AtualizacaoDeFoto> buscarAtualizacoes(@Param("usuarioIds") Collection<Long> usuarioIds);
}
