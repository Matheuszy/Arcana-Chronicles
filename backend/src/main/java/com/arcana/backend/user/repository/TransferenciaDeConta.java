package com.arcana.backend.user.repository;

import com.arcana.backend.user.model.PapelUsuario;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;

@Repository
public class TransferenciaDeConta {

    private static final String OUTRO_LADO_DA_AMIZADE =
            "CASE WHEN %1$s.remetente_id = %2$s THEN %1$s.destinatario_id ELSE %1$s.remetente_id END";

    private final NamedParameterJdbcTemplate jdbc;

    public TransferenciaDeConta(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void unificar(Long origemId, Long destinoId, String username, String senhaCriptografada,
                         PapelUsuario papelAtivo, LocalDateTime agora) {
        MapSqlParameterSource contas = new MapSqlParameterSource()
                .addValue("origem", origemId)
                .addValue("destino", destinoId)
                .addValue("username", username)
                .addValue("senha", senhaCriptografada)
                .addValue("papelAtivo", papelAtivo.name())
                .addValue("agora", agora);

        transferirMesas(contas);
        executar(contas, "UPDATE personagens SET owner_id = :destino WHERE owner_id = :origem");
        transferirConvitesDeMesa(contas);
        transferirBloqueios(contas);
        transferirAmizades(contas);
        transferirSuporte(contas);
        atualizarNomeExibido(contas);

        executar(contas, """
                UPDATE usuarios
                SET ultima_nota_vista = COALESCE(ultima_nota_vista,
                        (SELECT origem.ultima_nota_vista FROM usuarios origem WHERE origem.id = :origem))
                WHERE id = :destino
                """);
        executar(contas, "DELETE FROM usuarios WHERE id = :origem");
        executar(contas, """
                UPDATE usuarios
                SET username = :username, password = :senha, papel_ativo = :papelAtivo
                WHERE id = :destino
                """);
    }

    private void transferirSuporte(MapSqlParameterSource contas) {
        executar(contas, "UPDATE suporte_chamados SET autor_id = :destino WHERE autor_id = :origem");
        executar(contas, "UPDATE suporte_mensagens SET autor_id = :destino WHERE autor_id = :origem");
        executar(contas, """
                DELETE FROM capa_denuncias c
                WHERE c.denunciante_id = :origem
                  AND EXISTS (SELECT 1 FROM capa_denuncias d
                              WHERE d.denunciante_id = :destino
                                AND d.mesa_id = c.mesa_id
                                AND d.capa_atualizada_em = c.capa_atualizada_em)
                """);
        executar(contas, "UPDATE capa_denuncias SET denunciante_id = :destino WHERE denunciante_id = :origem");
    }

    private void transferirMesas(MapSqlParameterSource contas) {
        executar(contas, """
                DELETE FROM mesa_participantes p
                USING mesas m
                WHERE p.mesa_id = m.id
                  AND m.master_id IN (:origem, :destino)
                  AND p.user_id IN (:origem, :destino)
                  AND p.user_id <> m.master_id
                """);
        executar(contas, """
                DELETE FROM solicitacoes_entrada s
                USING mesas m
                WHERE s.mesa_id = m.id
                  AND m.master_id IN (:origem, :destino)
                  AND s.user_id IN (:origem, :destino)
                """);
        executar(contas, """
                DELETE FROM mesa_participantes p
                WHERE p.user_id = :origem
                  AND EXISTS (SELECT 1 FROM mesa_participantes d WHERE d.mesa_id = p.mesa_id AND d.user_id = :destino)
                """);
        executar(contas, """
                DELETE FROM solicitacoes_entrada s
                WHERE s.user_id = :origem
                  AND s.status = 'PENDENTE'
                  AND EXISTS (SELECT 1 FROM solicitacoes_entrada d
                              WHERE d.mesa_id = s.mesa_id AND d.user_id = :destino AND d.status = 'PENDENTE')
                """);
        executar(contas, "UPDATE mesa_participantes SET user_id = :destino WHERE user_id = :origem");
        executar(contas, "UPDATE solicitacoes_entrada SET user_id = :destino WHERE user_id = :origem");
        executar(contas, "UPDATE mesas SET master_id = :destino WHERE master_id = :origem");
    }

    private void transferirConvitesDeMesa(MapSqlParameterSource contas) {
        executar(contas, """
                DELETE FROM convites_mesa
                WHERE remetente_id IN (:origem, :destino) AND convidado_id IN (:origem, :destino)
                """);
        executar(contas, """
                DELETE FROM convites_mesa c
                USING mesas m
                WHERE c.mesa_id = m.id AND m.master_id = :destino AND c.convidado_id IN (:origem, :destino)
                """);
        executar(contas, """
                DELETE FROM convites_mesa c
                WHERE c.convidado_id = :origem
                  AND c.status = 'PENDENTE'
                  AND EXISTS (SELECT 1 FROM convites_mesa d
                              WHERE d.mesa_id = c.mesa_id AND d.convidado_id = :destino AND d.status = 'PENDENTE')
                """);
        executar(contas, "UPDATE convites_mesa SET remetente_id = :destino WHERE remetente_id = :origem");
        executar(contas, "UPDATE convites_mesa SET convidado_id = :destino WHERE convidado_id = :origem");
    }

    private void transferirBloqueios(MapSqlParameterSource contas) {
        executar(contas, """
                DELETE FROM bloqueios_usuario
                WHERE bloqueador_id IN (:origem, :destino) AND bloqueado_id IN (:origem, :destino)
                """);
        executar(contas, """
                DELETE FROM bloqueios_usuario b
                WHERE b.bloqueador_id = :origem
                  AND EXISTS (SELECT 1 FROM bloqueios_usuario d
                              WHERE d.bloqueador_id = :destino AND d.bloqueado_id = b.bloqueado_id)
                """);
        executar(contas, """
                DELETE FROM bloqueios_usuario b
                WHERE b.bloqueado_id = :origem
                  AND EXISTS (SELECT 1 FROM bloqueios_usuario d
                              WHERE d.bloqueado_id = :destino AND d.bloqueador_id = b.bloqueador_id)
                """);
        executar(contas, "UPDATE bloqueios_usuario SET bloqueador_id = :destino WHERE bloqueador_id = :origem");
        executar(contas, "UPDATE bloqueios_usuario SET bloqueado_id = :destino WHERE bloqueado_id = :origem");
    }

    private void transferirAmizades(MapSqlParameterSource contas) {
        String amigoDaOrigem = OUTRO_LADO_DA_AMIZADE.formatted("o", ":origem");
        String amigoDoDestino = OUTRO_LADO_DA_AMIZADE.formatted("d", ":destino");

        executar(contas, """
                DELETE FROM solicitacoes_amizade
                WHERE remetente_id IN (:origem, :destino) AND destinatario_id IN (:origem, :destino)
                """);
        executar(contas, """
                DELETE FROM solicitacoes_amizade d
                WHERE d.status = 'PENDENTE'
                  AND :destino IN (d.remetente_id, d.destinatario_id)
                  AND EXISTS (SELECT 1 FROM solicitacoes_amizade o
                              WHERE o.status = 'ACEITA'
                                AND :origem IN (o.remetente_id, o.destinatario_id)
                                AND %s = %s)
                """.formatted(amigoDaOrigem, amigoDoDestino));
        executar(contas, """
                DELETE FROM solicitacoes_amizade o
                WHERE o.status IN ('PENDENTE', 'ACEITA')
                  AND :origem IN (o.remetente_id, o.destinatario_id)
                  AND EXISTS (SELECT 1 FROM solicitacoes_amizade d
                              WHERE d.status IN ('PENDENTE', 'ACEITA')
                                AND :destino IN (d.remetente_id, d.destinatario_id)
                                AND %s = %s)
                """.formatted(amigoDoDestino, amigoDaOrigem));
        executar(contas, "UPDATE solicitacoes_amizade SET remetente_id = :destino WHERE remetente_id = :origem");
        executar(contas, "UPDATE solicitacoes_amizade SET destinatario_id = :destino WHERE destinatario_id = :origem");

        String bloqueadaEntreOsDois = """
                :destino IN (s.remetente_id, s.destinatario_id)
                  AND EXISTS (SELECT 1 FROM bloqueios_usuario b
                              WHERE (b.bloqueador_id = s.remetente_id AND b.bloqueado_id = s.destinatario_id)
                                 OR (b.bloqueador_id = s.destinatario_id AND b.bloqueado_id = s.remetente_id))
                """;
        executar(contas, "UPDATE solicitacoes_amizade s SET status = 'CANCELADA', decided_at = :agora "
                + "WHERE s.status = 'PENDENTE' AND " + bloqueadaEntreOsDois);
        executar(contas, "DELETE FROM solicitacoes_amizade s WHERE s.status = 'ACEITA' AND " + bloqueadaEntreOsDois);
    }

    private void atualizarNomeExibido(MapSqlParameterSource contas) {
        executar(contas, "UPDATE mesas SET master_name = :username WHERE master_id = :destino");
        executar(contas, "UPDATE mesa_participantes SET display_name = :username WHERE user_id = :destino");
        executar(contas, "UPDATE solicitacoes_entrada SET display_name = :username WHERE user_id = :destino");
    }

    private void executar(MapSqlParameterSource contas, String sql) {
        jdbc.update(sql, contas);
    }
}
