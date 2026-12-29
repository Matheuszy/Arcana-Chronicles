package com.arcana.backend.chat.combate;

import com.arcana.backend.character.model.NivelDeCarga;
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
import java.util.BitSet;
import java.util.EnumMap;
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
        Combate.Fundo fundo = retrato.fundo();
        MapSqlParameterSource combate = new MapSqlParameterSource()
                .addValue("id", retrato.id())
                .addValue("mesaId", mesaId)
                .addValue("nome", retrato.nome())
                .addValue("mestreId", retrato.mestreId())
                .addValue("fase", retrato.fase().name())
                .addValue("rodada", retrato.rodada())
                .addValue("indiceDoTurno", retrato.indiceDoTurno())
                .addValue("monstrosAdicionados", retrato.monstrosAdicionados())
                .addValue("larguraDaArena", retrato.larguraDaArena())
                .addValue("alturaDaArena", retrato.alturaDaArena())
                .addValue("metrosPorQuadrado", retrato.metrosPorQuadrado())
                .addValue("fundoLarguraPx", fundo == null ? null : fundo.larguraPx())
                .addValue("fundoAlturaPx", fundo == null ? null : fundo.alturaPx())
                .addValue("fundoAtualizadoEm", fundo == null ? null : Timestamp.from(fundo.atualizadoEm()))
                .addValue("quadradoPx", fundo == null ? null : fundo.quadradoPx())
                .addValue("deslocamentoXPx", fundo == null ? null : fundo.deslocamentoXPx())
                .addValue("deslocamentoYPx", fundo == null ? null : fundo.deslocamentoYPx())
                .addValue("linhasVisiveis", fundo == null ? null : fundo.linhasVisiveis())
                .addValue("fundoEmPreparo", fundo != null && fundo.emPreparo())
                .addValue("sombra", bytesDe(retrato, Combate.Camada.SOMBRA))
                .addValue("nevoa", bytesDe(retrato, Combate.Camada.NEVOA))
                .addValue("chuva", bytesDe(retrato, Combate.Camada.CHUVA))
                .addValue("neve", bytesDe(retrato, Combate.Camada.NEVE))
                .addValue("brasas", bytesDe(retrato, Combate.Camada.BRASAS))
                .addValue("criadoEm", Timestamp.from(retrato.criadoEm()))
                .addValue("atualizadoEm", Timestamp.from(Instant.now(clock)));
        jdbc.update("""
                INSERT INTO mesa_combates (id, mesa_id, nome, mestre_id, fase, rodada, indice_do_turno,
                                           monstros_adicionados, arena_largura, arena_altura, metros_por_quadrado,
                                           fundo_largura_px, fundo_altura_px, fundo_atualizado_em, quadrado_px,
                                           deslocamento_x_px, deslocamento_y_px, linhas_visiveis,
                                           fundo_em_preparo, sombra_celulas, nevoa_celulas, chuva_celulas,
                                           neve_celulas, brasas_celulas, criado_em, atualizado_em)
                VALUES (:id, :mesaId, :nome, :mestreId, :fase, :rodada, :indiceDoTurno,
                        :monstrosAdicionados, :larguraDaArena, :alturaDaArena, :metrosPorQuadrado,
                        :fundoLarguraPx, :fundoAlturaPx, :fundoAtualizadoEm, :quadradoPx,
                        :deslocamentoXPx, :deslocamentoYPx, :linhasVisiveis,
                        :fundoEmPreparo, :sombra, :nevoa, :chuva,
                        :neve, :brasas, :criadoEm, :atualizadoEm)
                ON CONFLICT (id) DO UPDATE SET
                    nome = EXCLUDED.nome,
                    fase = EXCLUDED.fase,
                    rodada = EXCLUDED.rodada,
                    indice_do_turno = EXCLUDED.indice_do_turno,
                    monstros_adicionados = EXCLUDED.monstros_adicionados,
                    arena_largura = EXCLUDED.arena_largura,
                    arena_altura = EXCLUDED.arena_altura,
                    metros_por_quadrado = EXCLUDED.metros_por_quadrado,
                    fundo_largura_px = EXCLUDED.fundo_largura_px,
                    fundo_altura_px = EXCLUDED.fundo_altura_px,
                    fundo_atualizado_em = EXCLUDED.fundo_atualizado_em,
                    quadrado_px = EXCLUDED.quadrado_px,
                    deslocamento_x_px = EXCLUDED.deslocamento_x_px,
                    deslocamento_y_px = EXCLUDED.deslocamento_y_px,
                    linhas_visiveis = EXCLUDED.linhas_visiveis,
                    fundo_em_preparo = EXCLUDED.fundo_em_preparo,
                    sombra_celulas = EXCLUDED.sombra_celulas,
                    nevoa_celulas = EXCLUDED.nevoa_celulas,
                    chuva_celulas = EXCLUDED.chuva_celulas,
                    neve_celulas = EXCLUDED.neve_celulas,
                    brasas_celulas = EXCLUDED.brasas_celulas,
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
                    rerolagem_liberada, aguardando_fim_do_turno, oculto, reacao_usada, reacao_tipo, reacao_descricao,
                    token_x, token_y, tamanho, categoria, vida_atual, vida_maxima, vida_visivel, carga, cor_da_regua)
                VALUES (:combateId, :entradaId, :sequencia, :posicaoNaOrdem, :tipo,
                    :controladorId, :personagemId, :grupo, :nomeJogador, :nomePersonagem, :modificadorDestreza,
                    :bonusIniciativa, :iniciativaDados, :iniciativaMantido, :iniciativaTotal, :iniciativaModo,
                    :rerolagemLiberada, :aguardandoFimDoTurno, :oculto, :reacaoUsada, :reacaoTipo, :reacaoDescricao,
                    :tokenX, :tokenY, :tamanho, :categoria, :vidaAtual, :vidaMaxima, :vidaVisivel, :carga, :corDaRegua)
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
                linha.getInt("arena_largura"),
                linha.getInt("arena_altura"),
                linha.getDouble("metros_por_quadrado"),
                fundoDaLinha(linha),
                efeitosDaLinha(linha),
                List.copyOf(entradasPorCombate.getOrDefault(linha.getString("id"), List.of()))));
    }

    private static final Map<Combate.Camada, String> COLUNAS_DOS_EFEITOS = Map.of(
            Combate.Camada.SOMBRA, "sombra_celulas",
            Combate.Camada.NEVOA, "nevoa_celulas",
            Combate.Camada.CHUVA, "chuva_celulas",
            Combate.Camada.NEVE, "neve_celulas",
            Combate.Camada.BRASAS, "brasas_celulas");

    private static byte[] bytesDe(RetratoDoCombate retrato, Combate.Camada camada) {
        BitSet celulas = retrato.efeitos() == null ? null : retrato.efeitos().get(camada);
        return celulas == null || celulas.isEmpty() ? null : celulas.toByteArray();
    }

    private static Map<Combate.Camada, BitSet> efeitosDaLinha(ResultSet linha) throws SQLException {
        Map<Combate.Camada, BitSet> efeitos = new EnumMap<>(Combate.Camada.class);
        for (Map.Entry<Combate.Camada, String> coluna : COLUNAS_DOS_EFEITOS.entrySet()) {
            efeitos.put(coluna.getKey(), celulasDaLinha(linha, coluna.getValue()));
        }
        return efeitos;
    }

    private static BitSet celulasDaLinha(ResultSet linha, String coluna) throws SQLException {
        byte[] bytes = linha.getBytes(coluna);
        return bytes == null ? new BitSet() : BitSet.valueOf(bytes);
    }

    private static Combate.Fundo fundoDaLinha(ResultSet linha) throws SQLException {
        Integer larguraPx = linha.getObject("fundo_largura_px", Integer.class);
        if (larguraPx == null) {
            return null;
        }
        return new Combate.Fundo(
                larguraPx,
                linha.getInt("fundo_altura_px"),
                linha.getTimestamp("fundo_atualizado_em").toInstant(),
                linha.getInt("quadrado_px"),
                linha.getInt("deslocamento_x_px"),
                linha.getInt("deslocamento_y_px"),
                linha.getBoolean("linhas_visiveis"),
                linha.getBoolean("fundo_em_preparo"));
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
                .addValue("reacaoDescricao", reacao == null ? null : reacao.descricao())
                .addValue("tokenX", entrada.posicao() == null ? null : entrada.posicao().x())
                .addValue("tokenY", entrada.posicao() == null ? null : entrada.posicao().y())
                .addValue("tamanho", entrada.tamanho().name())
                .addValue("categoria", entrada.categoria() == null ? null : entrada.categoria().name())
                .addValue("vidaAtual", entrada.vida() == null ? null : entrada.vida().atual())
                .addValue("vidaMaxima", entrada.vida() == null ? null : entrada.vida().maxima())
                .addValue("vidaVisivel", entrada.vidaVisivel())
                .addValue("carga", entrada.carga() == null ? null : entrada.carga().name())
                .addValue("corDaRegua", entrada.corDaRegua());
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
        String categoria = linha.getString("categoria");
        Integer tokenX = linha.getObject("token_x", Integer.class);
        Integer tokenY = linha.getObject("token_y", Integer.class);
        Integer vidaAtual = linha.getObject("vida_atual", Integer.class);
        Integer vidaMaxima = linha.getObject("vida_maxima", Integer.class);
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
                reacao,
                tokenX == null || tokenY == null ? null : new Combate.Posicao(tokenX, tokenY),
                Combate.Tamanho.valueOf(linha.getString("tamanho")),
                categoria == null ? null : Combate.Categoria.valueOf(categoria),
                vidaAtual == null || vidaMaxima == null ? null : new Combate.Vida(vidaAtual, vidaMaxima),
                linha.getBoolean("vida_visivel"),
                cargaDaLinha(linha.getString("carga")),
                linha.getString("cor_da_regua"));
    }

    private static NivelDeCarga cargaDaLinha(String carga) {
        return carga == null ? NivelDeCarga.NORMAL : NivelDeCarga.valueOf(carga);
    }

    private static String juntarDados(List<Integer> dados) {
        return dados.stream().map(String::valueOf).collect(Collectors.joining(SEPARADOR_DOS_DADOS));
    }

    private static List<Integer> separarDados(String dados) {
        return Arrays.stream(dados.split(SEPARADOR_DOS_DADOS)).map(Integer::valueOf).toList();
    }
}
