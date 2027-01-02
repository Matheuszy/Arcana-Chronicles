package com.arcana.backend.painel.repository;

import com.arcana.backend.support.model.StatusChamado;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Repository
public class ConsultasDoPainel {

    public record LinhaDeUsuario(
            Long id,
            String username,
            String papel,
            LocalDateTime criadoEm,
            long mesasComoMestre,
            long participacoesComoJogador,
            long fichas,
            long chamados,
            LocalDateTime suspensaEm,
            LocalDateTime suspensaAte,
            String suspensaoMotivo
    ) {}

    public record LinhaDeMesa(
            Long id,
            String nome,
            String mestre,
            String status,
            LocalDateTime criadaEm,
            long jogadores,
            boolean temCapa,
            boolean capaOculta
    ) {}

    private static final String FILTRO_DE_MESA =
            " WHERE (:busca = '' OR m.name ILIKE :padrao ESCAPE '\\' OR m.master_name ILIKE :padrao ESCAPE '\\') ";

    private static final String FILTRO_POR_USERNAME = " WHERE (:busca = '' OR u.username ILIKE :padrao ESCAPE '\\') ";

    private final NamedParameterJdbcTemplate jdbc;

    public ConsultasDoPainel(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public long contarUsuarios() {
        return contar("SELECT COUNT(*) FROM usuarios", new MapSqlParameterSource());
    }

    public long contarCadastrosDesde(LocalDateTime inicio) {
        return contar("SELECT COUNT(*) FROM usuarios WHERE criado_em >= :inicio",
                new MapSqlParameterSource("inicio", Timestamp.valueOf(inicio)));
    }

    public Map<String, Long> contarMesasPorStatus() {
        Map<String, Long> contagem = new LinkedHashMap<>();
        jdbc.query("SELECT status, COUNT(*) AS total FROM mesas GROUP BY status ORDER BY status",
                linha -> {
                    contagem.put(linha.getString("status"), linha.getLong("total"));
                });
        return contagem;
    }

    public long contarChamados(StatusChamado status) {
        return contar("SELECT COUNT(*) FROM suporte_chamados WHERE status = :status",
                new MapSqlParameterSource("status", status.name()));
    }

    public long contarUsuariosPorUsername(String busca) {
        return contar("SELECT COUNT(*) FROM usuarios u" + FILTRO_POR_USERNAME, filtro(busca));
    }

    public List<LinhaDeUsuario> listarUsuarios(String busca, int limite, int deslocamento) {
        MapSqlParameterSource parametros = filtro(busca)
                .addValue("limite", limite)
                .addValue("deslocamento", deslocamento);
        return jdbc.query("""
                SELECT u.id, u.username, u.papel, u.criado_em, u.suspensa_em, u.suspensa_ate, u.suspensao_motivo,
                       (SELECT COUNT(*) FROM mesas m WHERE m.master_id = u.id) AS mesas_como_mestre,
                       (SELECT COUNT(*) FROM mesa_participantes p
                         WHERE p.user_id = u.id AND p.role = 'JOGADOR') AS participacoes_como_jogador,
                       (SELECT COUNT(*) FROM personagens c WHERE c.owner_id = u.id) AS fichas,
                       (SELECT COUNT(*) FROM suporte_chamados s WHERE s.autor_id = u.id) AS chamados
                FROM usuarios u
                """ + FILTRO_POR_USERNAME + """
                ORDER BY u.id DESC
                LIMIT :limite OFFSET :deslocamento
                """, parametros, (linha, numero) -> {
            return new LinhaDeUsuario(
                    linha.getLong("id"),
                    linha.getString("username"),
                    linha.getString("papel"),
                    dataHora(linha.getTimestamp("criado_em")),
                    linha.getLong("mesas_como_mestre"),
                    linha.getLong("participacoes_como_jogador"),
                    linha.getLong("fichas"),
                    linha.getLong("chamados"),
                    dataHora(linha.getTimestamp("suspensa_em")),
                    dataHora(linha.getTimestamp("suspensa_ate")),
                    linha.getString("suspensao_motivo"));
        });
    }

    public long contarMesasPorBusca(String busca) {
        return contar("SELECT COUNT(*) FROM mesas m" + FILTRO_DE_MESA, filtro(busca));
    }

    public List<LinhaDeMesa> listarMesas(String busca, int limite, int deslocamento) {
        MapSqlParameterSource parametros = filtro(busca)
                .addValue("limite", limite)
                .addValue("deslocamento", deslocamento);
        return jdbc.query("""
                SELECT m.id, m.name, m.master_name, m.status, m.created_at,
                       (SELECT COUNT(*) FROM mesa_participantes p
                         WHERE p.mesa_id = m.id AND p.role = 'JOGADOR') AS jogadores,
                       c.mesa_id IS NOT NULL AS tem_capa,
                       COALESCE(c.oculta_por_denuncia, FALSE) AS capa_oculta
                FROM mesas m
                LEFT JOIN mesa_capas c ON c.mesa_id = m.id
                """ + FILTRO_DE_MESA + """
                ORDER BY m.id DESC
                LIMIT :limite OFFSET :deslocamento
                """, parametros, (linha, numero) -> new LinhaDeMesa(
                linha.getLong("id"),
                linha.getString("name"),
                linha.getString("master_name"),
                linha.getString("status"),
                dataHora(linha.getTimestamp("created_at")),
                linha.getLong("jogadores"),
                linha.getBoolean("tem_capa"),
                linha.getBoolean("capa_oculta")));
    }

    private static LocalDateTime dataHora(Timestamp valor) {
        return valor == null ? null : valor.toLocalDateTime();
    }

    private MapSqlParameterSource filtro(String busca) {
        String limpa = busca == null ? "" : busca.trim();
        String escapada = limpa.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
        return new MapSqlParameterSource()
                .addValue("busca", limpa)
                .addValue("padrao", "%" + escapada + "%");
    }

    private long contar(String sql, MapSqlParameterSource parametros) {
        Long total = jdbc.queryForObject(sql, parametros, Long.class);
        return total == null ? 0 : total;
    }
}
