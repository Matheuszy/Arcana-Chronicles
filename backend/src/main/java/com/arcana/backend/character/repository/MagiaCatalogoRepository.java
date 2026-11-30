package com.arcana.backend.character.repository;

import com.arcana.backend.character.model.MagiaCatalogo;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface MagiaCatalogoRepository extends Repository<MagiaCatalogo, String> {

    String PELO_NOME = "(m.nomeBusca like concat('%', :termo, '%') or m.nomeInglesBusca like concat('%', :termo, '%'))";

    @EntityGraph(attributePaths = "classes")
    @Query("select m from MagiaCatalogo m where " + PELO_NOME)
    List<MagiaCatalogo> buscarPorNome(@Param("termo") String termo);

    @EntityGraph(attributePaths = "classes")
    @Query("select m from MagiaCatalogo m where " + PELO_NOME + " and m.nivel = :nivel")
    List<MagiaCatalogo> buscarPorNomeENivel(@Param("termo") String termo, @Param("nivel") Integer nivel);

    @EntityGraph(attributePaths = "classes")
    @Query("select m from MagiaCatalogo m where " + PELO_NOME + " and m.nivel > :nivel")
    List<MagiaCatalogo> buscarPorNomeAcimaDoNivel(@Param("termo") String termo, @Param("nivel") Integer nivel);

    @EntityGraph(attributePaths = "classes")
    Optional<MagiaCatalogo> findById(String chave);
}
