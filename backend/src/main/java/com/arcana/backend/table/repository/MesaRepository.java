package com.arcana.backend.table.repository;

import com.arcana.backend.table.model.Mesa;
import com.arcana.backend.table.model.StatusMesa;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface MesaRepository extends JpaRepository<Mesa, Long> {

    /** Todas as mesas de um mestre */
    List<Mesa> findByMasterId(Long masterId);

    List<Mesa> findByParticipantsUserId(Long userId);

    List<Mesa> findByParticipantsCharacterId(Long characterId);

    boolean existsByParticipantsCharacterId(Long characterId);

    @Query("select count(m) > 0 from Mesa m where :npcId member of m.npcIds")
    boolean existsByNpcVinculado(@Param("npcId") Long npcId);

    /** Mesas por status (ex: só as ABERTAS) */
    List<Mesa> findByStatus(StatusMesa status);
}
