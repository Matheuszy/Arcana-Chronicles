package com.arcana.backend.chat.combate;

import com.arcana.backend.chat.dice.ModoRolagem;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Repository
public class CombatesSalvos implements ArmazemDeCombates {

    private static final String SEPARADOR_DOS_DADOS = ",";

    private final NamedParameterJdbcTemplate jdbc;
    private final Clock clock;

    public CombatesSalvos(NamedParameterJdbcTemplate jdbc, Clock clock) {
        this.jdbc = jdbc;
        this.clock = clock;
    }

    @Override
    @Transactional
    public void salvar(Long mesaId, RetratoDoCombate retrato) {
        MapSqlParameterSource combate = new MapSqlParameterSource()
                .addValue("id", retrato.id())
                .addValue("mesaId", mesaId)
                .addValue("nome", retrato.nome())
                .addValue("mestreId", retrato.mestreId())
                .addValue("fase", retrato.fase().name())
                .addValue("rodada", retrato.rodada())
                .addValue("indiceDoTurno", retrato.indiceDoTurno())
                .addValue("monstrosAdicionados", retrato.monstrosAdicionados())
                .addValue("criadoEm", Timestamp.from(retrato.criadoEm()))
                .addValue("atualizadoEm", Timestamp.from(Instant.now(clock)));
        jdbc.update("""
                INSERT INTO mesa_combates (id, mesa_id, nome, mestre_id, fase, rodada, indice_do_turno,
                                           monstros_adicionados, criado_em, atualizado_em)
                VALUES (:id, :mesaId, :nome, :mestreId, :fase, :rodada, :indiceDoTurno,
                        :monstrosAdicionados, :criadoEm, :atualizadoEm)
                ON CONFLICT (id) DO UPDATE SET
                    nome = EXCLUDED.nome,
                    fase = EXCLUDED.fase,
                    rodada = EXCLUDED.rodada,
                    indice_do_turno = EXCLUDED.indice_do_turno,
                    monstros_adicionados = EXCLUDED.monstros_adicionados,
                    atualizado_em = EXCLUDED.atualizado_em
                """, combate);

        jdbc.update("DELETE FROM mesa_combate_entradas WHERE combate_id = :id",
                new MapSqlParameterSource("id", retrato.id()));

        List<RetratoDoCombate.Entrada> entradas = retrato.entradas();
        MapSqlParameterSource[] linhas = new MapSqlParameterSource[entradas.size()];
        for (int sequencia = 0; sequencia < entradas.size(); sequencia++) {
            linhas[sequencia] = parametrosDaEntrada(retrato.id(), sequencia, entradas.get(sequencia));
        }
        jdbc.batchUpdate("""
                INSERT INTO mesa_combate_entradas (combate_id, entrada_id, sequencia, posicao_na_ordem, tipo,
                    controlador_id, personagem_id, grupo, nome_jogador, nome_personagem, modificador_destreza,
                    bonus_iniciativa, iniciativa_dados, iniciativa_mantido, iniciativa_total, iniciativa_modo,
                    rerolagem_liberada, aguardando_fim_do_turno, oculto, reacao_usada, reacao_tipo, reacao_descricao)
                VALUES (:combateId, :entradaId, :sequencia, :posicaoNaOrdem, :tipo,
                    :controladorId, :personagemId, :grupo, :nomeJogador, :nomePersonagem, :modificadorDestreza,
                    :bonusIniciativa, :iniciativaDados, :iniciativaMantido, :iniciativaTotal, :iniciativaModo,
                    :rerolagemLiberada, :aguardandoFimDoTurno, :oculto, :reacaoUsada, :reacaoTipo, :reacaoDescricao)
                """, linhas);
    }

    @Override
    public void apagar(String combateId) {
        jdbc.update("DELETE FROM mesa_combates WHERE id = :id", new MapSqlParameterSource("id", combateId));
    }

    @Override
    public void apagarDaMesa(Long mesaId) {
        jdbc.update("DELETE FROM mesa_combates WHERE mesa_id = :mesaId", new MapSqlParameterSource("mesaId", mesaId));
    }

    @Override
    @Transactional(readOnly = true)
    public List<RetratoDoCombate> daMesa(Long mesaId) {
        MapSqlParameterSource mesa = new MapSqlParameterSource("mesaId", mesaId);
        Map<String, List<RetratoDoCombate.Entrada>> entradasPorCombate = new LinkedHashMap<>();
        jdbc.query("""
                SELECT e.* FROM mesa_combate_entradas e
                JOIN mesa_combates c ON c.id = e.combate_id
                WHERE c.mesa_id = :mesaId
                ORDER BY e.combate_id, e.sequencia
                """, mesa, (ResultSet linha) -> {
            entradasPorCombate.computeIfAbsent(linha.getString("combate_id"), id -> new ArrayList<>())
                    .add(entradaDaLinha(linha));
        });
        return jdbc.query("""
                SELECT * FROM mesa_combates WHERE mesa_id = :mesaId ORDER BY criado_em, id
                """, mesa, (linha, numero) -> new RetratoDoCombate(
                linha.getString("id"),
                linha.getString("nome"),
                linha.getLong("mestre_id"),
                linha.getTimestamp("criado_em").toInstant(),
                Combate.Fase.valueOf(linha.getString("fase")),
                linha.getInt("rodada"),
                linha.getInt("indice_do_turno"),
                linha.getInt("monstros_adicionados"),
                List.copyOf(entradasPorCombate.getOrDefault(linha.getString("id"), List.of()))));
    }

    private MapSqlParameterSource parametrosDaEntrada(String combateId, int sequencia, RetratoDoCombate.Entrada entrada) {
        Iniciativa iniciativa = entrada.iniciativa();
        Combate.Reacao reacao = entrada.reacaoAberta();
        return new MapSqlParameterSource()
                .addValue("combateId", combateId)
                .addValue("entradaId", entrada.id())
                .addValue("sequencia", sequencia)
                .addValue("posicaoNaOrdem", entrada.posicaoNaOrdem())
                .addValue("tipo", entrada.tipo().name())
                .addValue("controladorId", entrada.controladorId())
                .addValue("personagemId", entrada.personagemId())
                .addValue("grupo", entrada.grupo())
                .addValue("nomeJogador", entrada.nomeJogador())
                .addValue("nomePersonagem", entrada.nomePersonagem())
                .addValue("modificadorDestreza", entrada.modificadorDestreza())
                .addValue("bonusIniciativa", entrada.bonusIniciativa())
                .addValue("iniciativaDados", iniciativa == null ? null : juntarDados(iniciativa.dados()))
                .addValue("iniciativaMantido", iniciativa == null ? null : iniciativa.mantido())
                .addValue("iniciativaTotal", iniciativa == null ? null : iniciativa.total())
                .addValue("iniciativaModo", iniciativa == null ? null : iniciativa.modo().name())
                .addValue("rerolagemLiberada", entrada.rerolagemLiberada())
                .addValue("aguardandoFimDoTurno", entrada.aguardandoFimDoTurno())
                .addValue("oculto", entrada.oculto())
                .addValue("reacaoUsada", entrada.reacaoUsada())
                .addValue("reacaoTipo", reacao == null ? null : reacao.tipo().name())
                .addValue("reacaoDescricao", reacao == null ? null : reacao.descricao());
    }

    private RetratoDoCombate.Entrada entradaDaLinha(ResultSet linha) throws SQLException {
        int modificadorDestreza = linha.getInt("modificador_destreza");
        int bonusIniciativa = linha.getInt("bonus_iniciativa");
        String dados = linha.getString("iniciativa_dados");
        Iniciativa iniciativa = dados == null ? null : new Iniciativa(
                separarDados(dados),
                linha.getInt("iniciativa_mantido"),
                modificadorDestreza,
                bonusIniciativa,
                linha.getInt("iniciativa_total"),
                ModoRolagem.valueOf(linha.getString("iniciativa_modo")));
        String tipoReacao = linha.getString("reacao_tipo");
        Combate.Reacao reacao = tipoReacao == null ? null
                : new Combate.Reacao(Combate.TipoReacao.valueOf(tipoReacao), linha.getString("reacao_descricao"));
        return new RetratoDoCombate.Entrada(
                linha.getString("entrada_id"),
                linha.getObject("posicao_na_ordem", Integer.class),
                Combate.TipoEntrada.valueOf(linha.getString("tipo")),
                linha.getLong("controlador_id"),
                linha.getObject("personagem_id", Long.class),
                linha.getString("grupo"),
                linha.getString("nome_jogador"),
                linha.getString("nome_personagem"),
                modificadorDestreza,
                bonusIniciativa,
                iniciativa,
                linha.getBoolean("rerolagem_liberada"),
                linha.getBoolean("aguardando_fim_do_turno"),
                linha.getBoolean("oculto"),
                linha.getBoolean("reacao_usada"),
                reacao);
    }

    private static String juntarDados(List<Integer> dados) {
        return dados.stream().map(String::valueOf).collect(Collectors.joining(SEPARADOR_DOS_DADOS));
    }

    private static List<Integer> separarDados(String dados) {
        return Arrays.stream(dados.split(SEPARADOR_DOS_DADOS)).map(Integer::valueOf).toList();
    }
}
