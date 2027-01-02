package com.arcana.backend.painel.repository;

import com.arcana.backend.painel.model.RegistroDeAuditoria;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RegistroDeAuditoriaRepository extends JpaRepository<RegistroDeAuditoria, Long> {

    Page<RegistroDeAuditoria> findAllByOrderByCriadoEmDescIdDesc(Pageable pagina);
}
