package com.arcana.backend.chat.combate;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.Optional;

@Repository
public class FundosDaArena {

    private final NamedParameterJdbcTemplate jdbc;

    public FundosDaArena(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void salvar(String combateId, String tipo, byte[] conteudo, Instant atualizadoEm) {
        jdbc.update("""
                INSERT INTO arena_fundos (combate_id, tipo, conteudo, atualizado_em)
                VALUES (:combateId, :tipo, :conteudo, :atualizadoEm)
                ON CONFLICT (combate_id) DO UPDATE SET
                    tipo = EXCLUDED.tipo,
                    conteudo = EXCLUDED.conteudo,
                    atualizado_em = EXCLUDED.atualizado_em
                """, new MapSqlParameterSource()
                .addValue("combateId", combateId)
                .addValue("tipo", tipo)
                .addValue("conteudo", conteudo)
                .addValue("atualizadoEm", Timestamp.from(atualizadoEm)));
    }

    public Optional<ImagemDoFundo> buscar(String combateId) {
        return jdbc.query("SELECT tipo, conteudo FROM arena_fundos WHERE combate_id = :combateId",
                        new MapSqlParameterSource("combateId", combateId),
                        (linha, numero) -> new ImagemDoFundo(linha.getString("tipo"), linha.getBytes("conteudo")))
                .stream()
                .findFirst();
    }

    public void apagar(String combateId) {
        jdbc.update("DELETE FROM arena_fundos WHERE combate_id = :combateId",
                new MapSqlParameterSource("combateId", combateId));
    }
}
