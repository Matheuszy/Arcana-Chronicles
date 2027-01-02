package com.arcana.backend.painel.service;

import com.arcana.backend.chat.sessao.GerenciadorMesasAtivas;
import com.arcana.backend.painel.NumerosDoPainelDto;
import com.arcana.backend.painel.PaginaDto;
import com.arcana.backend.painel.RegistroDeAuditoriaDto;
import com.arcana.backend.painel.UsuarioDoPainelDto;
import com.arcana.backend.painel.repository.ConsultasDoPainel;
import com.arcana.backend.painel.repository.RegistroDeAuditoriaRepository;
import com.arcana.backend.support.model.StatusChamado;
import com.arcana.backend.user.model.Usuario;
import com.arcana.backend.user.service.AcessoRoot;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class PainelService {

    public static final int TAMANHO_DA_PAGINA = 20;
    private static final int LIMITE_DA_BUSCA = 100;

    private final ConsultasDoPainel consultas;
    private final RegistroDeAuditoriaRepository auditoriaRepository;
    private final GerenciadorMesasAtivas mesasAtivas;
    private final AcessoRoot acessoRoot;
    private final Clock clock;

    public PainelService(ConsultasDoPainel consultas, RegistroDeAuditoriaRepository auditoriaRepository,
                         GerenciadorMesasAtivas mesasAtivas, AcessoRoot acessoRoot, Clock clock) {
        this.consultas = consultas;
        this.auditoriaRepository = auditoriaRepository;
        this.mesasAtivas = mesasAtivas;
        this.acessoRoot = acessoRoot;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public NumerosDoPainelDto numeros(Usuario root) {
        acessoRoot.exigirRoot(root);
        return new NumerosDoPainelDto(
                consultas.contarUsuarios(),
                consultas.contarCadastrosDesde(LocalDateTime.now(clock).minusDays(7)),
                consultas.contarMesasPorStatus(),
                mesasAtivas.ativas().size(),
                consultas.contarChamados(StatusChamado.ABERTO),
                consultas.contarChamados(StatusChamado.EM_ANDAMENTO));
    }

    @Transactional(readOnly = true)
    public PaginaDto<UsuarioDoPainelDto> usuarios(Usuario root, String busca, int pagina) {
        acessoRoot.exigirRoot(root);
        String termo = busca == null ? "" : busca.trim();
        if (termo.length() > LIMITE_DA_BUSCA) {
            throw new IllegalArgumentException("A busca deve ter no máximo " + LIMITE_DA_BUSCA + " caracteres.");
        }
        int paginaValida = Math.max(pagina, 0);
        LocalDateTime agora = LocalDateTime.now(clock);
        List<UsuarioDoPainelDto> itens = consultas
                .listarUsuarios(termo, TAMANHO_DA_PAGINA, paginaValida * TAMANHO_DA_PAGINA).stream()
                .map(linha -> new UsuarioDoPainelDto(
                        linha.id(),
                        linha.username(),
                        linha.papel(),
                        linha.criadoEm(),
                        acessoRoot.ehUsernameRoot(linha.username()),
                        linha.mesasComoMestre(),
                        linha.participacoesComoJogador(),
                        linha.fichas(),
                        linha.chamados(),
                        estaSuspensa(linha, agora),
                        linha.suspensaAte(),
                        linha.suspensaoMotivo()))
                .toList();
        return PaginaDto.de(itens, paginaValida, TAMANHO_DA_PAGINA, consultas.contarUsuariosPorUsername(termo));
    }

    private static boolean estaSuspensa(ConsultasDoPainel.LinhaDeUsuario linha, LocalDateTime agora) {
        return linha.suspensaEm() != null && (linha.suspensaAte() == null || linha.suspensaAte().isAfter(agora));
    }

    @Transactional(readOnly = true)
    public PaginaDto<RegistroDeAuditoriaDto> auditoria(Usuario root, int pagina) {
        acessoRoot.exigirRoot(root);
        int paginaValida = Math.max(pagina, 0);
        Page<RegistroDeAuditoriaDto> registros = auditoriaRepository
                .findAllByOrderByCriadoEmDescIdDesc(PageRequest.of(paginaValida, TAMANHO_DA_PAGINA))
                .map(RegistroDeAuditoriaDto::from);
        return PaginaDto.de(registros.getContent(), paginaValida, TAMANHO_DA_PAGINA, registros.getTotalElements());
    }
}
