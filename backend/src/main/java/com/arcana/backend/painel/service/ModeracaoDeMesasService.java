package com.arcana.backend.painel.service;

import com.arcana.backend.chat.sessao.GerenciadorMesasAtivas;
import com.arcana.backend.config.exception.RecursoNaoEncontradoException;
import com.arcana.backend.painel.MesaDoPainelDto;
import com.arcana.backend.painel.PaginaDto;
import com.arcana.backend.painel.model.AcaoDoPainel;
import com.arcana.backend.painel.model.TipoDeAlvo;
import com.arcana.backend.painel.repository.ConsultasDoPainel;
import com.arcana.backend.support.model.DecisaoCapa;
import com.arcana.backend.support.service.SuporteService;
import com.arcana.backend.table.model.Mesa;
import com.arcana.backend.table.repository.MesaRepository;
import com.arcana.backend.table.service.CapaDaMesaService;
import com.arcana.backend.table.service.MesaService;
import com.arcana.backend.user.model.Usuario;
import com.arcana.backend.user.service.AcessoRoot;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ModeracaoDeMesasService {

    static final String AVISO_DE_ENCERRAMENTO = "A equipe do Arcana encerrou esta mesa.";
    static final String AVISO_DE_EXCLUSAO = "A equipe do Arcana excluiu esta mesa.";
    private static final int LIMITE_DA_BUSCA = 100;

    private final ConsultasDoPainel consultas;
    private final MesaRepository mesaRepository;
    private final MesaService mesaService;
    private final CapaDaMesaService capaDaMesaService;
    private final SuporteService suporteService;
    private final GerenciadorMesasAtivas mesasAtivas;
    private final AcessoRoot acessoRoot;
    private final AuditoriaDoPainel auditoria;

    public ModeracaoDeMesasService(ConsultasDoPainel consultas, MesaRepository mesaRepository,
                                   MesaService mesaService, CapaDaMesaService capaDaMesaService,
                                   SuporteService suporteService, GerenciadorMesasAtivas mesasAtivas,
                                   AcessoRoot acessoRoot, AuditoriaDoPainel auditoria) {
        this.consultas = consultas;
        this.mesaRepository = mesaRepository;
        this.mesaService = mesaService;
        this.capaDaMesaService = capaDaMesaService;
        this.suporteService = suporteService;
        this.mesasAtivas = mesasAtivas;
        this.acessoRoot = acessoRoot;
        this.auditoria = auditoria;
    }

    @Transactional(readOnly = true)
    public PaginaDto<MesaDoPainelDto> listar(Usuario root, String busca, int pagina) {
        acessoRoot.exigirRoot(root);
        String termo = busca == null ? "" : busca.trim();
        if (termo.length() > LIMITE_DA_BUSCA) {
            throw new IllegalArgumentException("A busca deve ter no máximo " + LIMITE_DA_BUSCA + " caracteres.");
        }
        int paginaValida = Math.max(pagina, 0);
        List<MesaDoPainelDto> itens = consultas
                .listarMesas(termo, PainelService.TAMANHO_DA_PAGINA, paginaValida * PainelService.TAMANHO_DA_PAGINA)
                .stream()
                .map(linha -> new MesaDoPainelDto(
                        linha.id(),
                        linha.nome(),
                        linha.mestre(),
                        linha.status(),
                        linha.criadaEm(),
                        linha.jogadores(),
                        mesasAtivas.possuiSessaoAtiva(linha.id()),
                        linha.temCapa(),
                        linha.capaOculta()))
                .toList();
        return PaginaDto.de(itens, paginaValida, PainelService.TAMANHO_DA_PAGINA,
                consultas.contarMesasPorBusca(termo));
    }

    @Transactional
    public void encerrar(Usuario root, Long mesaId, String motivo) {
        acessoRoot.exigirRoot(root);
        Mesa mesa = mesaService.encerrarPelaModeracao(mesaId, AVISO_DE_ENCERRAMENTO);
        auditoria.registrar(root, AcaoDoPainel.ENCERRAR_MESA, TipoDeAlvo.MESA, mesaId, descricao(mesa), motivo);
    }

    @Transactional
    public void excluir(Usuario root, Long mesaId, String motivo) {
        acessoRoot.exigirRoot(root);
        Mesa mesa = mesaService.excluirPelaModeracao(mesaId, AVISO_DE_EXCLUSAO);
        auditoria.registrar(root, AcaoDoPainel.EXCLUIR_MESA, TipoDeAlvo.MESA, mesaId, descricao(mesa), motivo);
    }

    @Transactional
    public void removerCapa(Usuario root, Long mesaId, String motivo) {
        acessoRoot.exigirRoot(root);
        Mesa mesa = mesaRepository.findById(mesaId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Mesa não encontrada."));
        if (!capaDaMesaService.estados(List.of(mesaId)).containsKey(mesaId)) {
            throw new RecursoNaoEncontradoException("Esta mesa não tem capa.");
        }
        capaDaMesaService.removerAposAnalise(mesaId);
        suporteService.encerrarDenunciasPendentesDaCapa(mesaId, root, DecisaoCapa.REMOVIDA);
        auditoria.registrar(root, AcaoDoPainel.REMOVER_CAPA, TipoDeAlvo.MESA, mesaId, descricao(mesa), motivo);
    }

    private static String descricao(Mesa mesa) {
        return "\"" + mesa.getName() + "\" de " + mesa.getMasterName();
    }
}
