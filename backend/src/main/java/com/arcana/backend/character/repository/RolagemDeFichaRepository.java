package com.arcana.backend.character.repository;

import com.arcana.backend.character.model.RolagemDeFicha;
import com.arcana.backend.character.model.TipoRolagemFicha;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.stream.Stream;

public interface RolagemDeFichaRepository extends JpaRepository<RolagemDeFicha, Long> {

    List<RolagemDeFicha> findTop50ByPersonagemIdAndTipoNotOrderByCreatedAtDescIdDesc(Long personagemId,
                                                                                     TipoRolagemFicha tipo);

    List<RolagemDeFicha> findByPersonagemIdAndTipoOrderByCreatedAtDescIdDesc(Long personagemId, TipoRolagemFicha tipo);

    default List<RolagemDeFicha> historico(Long personagemId) {
        return Stream.concat(
                findByPersonagemIdAndTipoOrderByCreatedAtDescIdDesc(personagemId, TipoRolagemFicha.ATRIBUTOS).stream(),
                findTop50ByPersonagemIdAndTipoNotOrderByCreatedAtDescIdDesc(personagemId, TipoRolagemFicha.ATRIBUTOS)
                        .stream()
        ).toList();
    }

    @Modifying
    @Query(value = """
            DELETE FROM ficha_rolagens
            WHERE personagem_id = :personagemId
              AND tipo <> 'ATRIBUTOS'
              AND id NOT IN (
                  SELECT id FROM ficha_rolagens
                  WHERE personagem_id = :personagemId
                    AND tipo <> 'ATRIBUTOS'
                  ORDER BY created_at DESC, id DESC
                  LIMIT :limite
              )
            """, nativeQuery = true)
    int manterApenasAsMaisRecentes(@Param("personagemId") Long personagemId, @Param("limite") int limite);
}
