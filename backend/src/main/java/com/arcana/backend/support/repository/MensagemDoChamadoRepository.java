package com.arcana.backend.support.repository;

import com.arcana.backend.support.model.MensagemDoChamado;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MensagemDoChamadoRepository extends JpaRepository<MensagemDoChamado, Long> {

    List<MensagemDoChamado> findByChamadoIdOrderByCriadaEmAscIdAsc(Long chamadoId);
}
