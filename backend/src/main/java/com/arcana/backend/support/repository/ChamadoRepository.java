package com.arcana.backend.support.repository;

import com.arcana.backend.support.model.CategoriaChamado;
import com.arcana.backend.support.model.Chamado;
import com.arcana.backend.support.model.StatusChamado;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface ChamadoRepository extends JpaRepository<Chamado, Long> {

    List<Chamado> findByAutorIdOrderByAtualizadoEmDesc(Long autorId);

    List<Chamado> findByStatusInAndCategoriaInOrderByAtualizadoEmDesc(
            Collection<StatusChamado> status, Collection<CategoriaChamado> categorias);

    List<Chamado> findByMesaIdAndCategoriaAndDecisaoCapaIsNull(Long mesaId, CategoriaChamado categoria);

    long countByAutorIdAndStatusNot(Long autorId, StatusChamado status);

    long countByStatus(StatusChamado status);
}
