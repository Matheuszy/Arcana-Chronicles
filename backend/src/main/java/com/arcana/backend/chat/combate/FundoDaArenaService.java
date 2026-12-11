package com.arcana.backend.chat.combate;

import com.arcana.backend.character.model.FormatoDeFoto;
import com.arcana.backend.chat.CombateChat;
import com.arcana.backend.chat.sessao.GerenciadorMesasAtivas;
import com.arcana.backend.chat.sessao.MesaAtiva;
import com.arcana.backend.config.exception.RecursoNaoEncontradoException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;
import java.time.Clock;
import java.time.Instant;
import java.util.Optional;

@Service
public class FundoDaArenaService {

    public static final int TAMANHO_MAXIMO_EM_BYTES = 800 * 1024;
    public static final int LADO_MAXIMO_EM_PX = 4096;

    private final CombatesVisiveis combatesVisiveis;
    private final GerenciadorMesasAtivas mesasAtivas;
    private final CombateChat combateChat;
    private final FundosDaArena fundos;
    private final Clock clock;

    public FundoDaArenaService(CombatesVisiveis combatesVisiveis, GerenciadorMesasAtivas mesasAtivas,
                               CombateChat combateChat, FundosDaArena fundos, Clock clock) {
        this.combatesVisiveis = combatesVisiveis;
        this.mesasAtivas = mesasAtivas;
        this.combateChat = combateChat;
        this.fundos = fundos;
        this.clock = clock;
    }

    public Optional<ImagemDoFundo> buscar(Long mesaId, String combateId, Long usuarioId) {
        CombatesVisiveis.CombateVisivel visivel = combatesVisiveis.exigirVisivel(mesaId, combateId, usuarioId);
        Combate.Fundo fundo = visivel.combate().fundo();
        if (fundo == null || (fundo.emPreparo() && !visivel.mestre())) {
            return Optional.empty();
        }
        return fundos.buscar(combateId);
    }

    public void salvar(Long mesaId, String combateId, Long usuarioId, InputStream corpo) {
        salvar(mesaId, combateId, usuarioId, corpo, false);
    }

    public void salvar(Long mesaId, String combateId, Long usuarioId, InputStream corpo, boolean preparar) {
        MesaAtiva mesa = mesaDoMestre(mesaId, combateId, usuarioId);
        byte[] conteudo = ler(corpo);
        if (conteudo.length == 0) {
            throw new IllegalArgumentException("Envie uma imagem para o fundo da Arena.");
        }
        if (conteudo.length > TAMANHO_MAXIMO_EM_BYTES) {
            throw new IllegalArgumentException(
                    "A imagem de fundo deve ter no máximo " + TAMANHO_MAXIMO_EM_BYTES / 1024 + " KB.");
        }
        FormatoDeFoto formato = FormatoDeFoto.detectar(conteudo)
                .orElseThrow(() -> new IllegalArgumentException("O fundo deve ser uma imagem WebP, PNG ou JPEG."));
        DimensoesDaImagem dimensoes = DimensoesDaImagem.ler(conteudo)
                .orElseThrow(() -> new IllegalArgumentException("Não foi possível ler o tamanho da imagem."));
        if (dimensoes.largura() > LADO_MAXIMO_EM_PX || dimensoes.altura() > LADO_MAXIMO_EM_PX) {
            throw new IllegalArgumentException(
                    "A imagem de fundo deve ter no máximo " + LADO_MAXIMO_EM_PX + " pixels de cada lado.");
        }
        Instant agora = clock.instant();
        mesa.combate().retratoDe(combateId)
                .map(Combate::restaurar)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Combate não encontrado."))
                .definirFundo(dimensoes.largura(), dimensoes.altura(), agora, preparar);
        fundos.salvar(combateId, formato.tipo(), conteudo, agora);
        combateChat.publicandoMudancas(mesa, () -> mesa.combate().alterar(combateId,
                combate -> combate.definirFundo(dimensoes.largura(), dimensoes.altura(), agora, preparar)));
    }

    public void remover(Long mesaId, String combateId, Long usuarioId) {
        MesaAtiva mesa = mesaDoMestre(mesaId, combateId, usuarioId);
        combateChat.publicandoMudancas(mesa, () -> mesa.combate().alterar(combateId, Combate::removerFundo));
        fundos.apagar(combateId);
    }

    private MesaAtiva mesaDoMestre(Long mesaId, String combateId, Long usuarioId) {
        if (!combatesVisiveis.ehMestre(mesaId, usuarioId)) {
            throw new AccessDeniedException("Apenas o mestre pode mudar o fundo da Arena.");
        }
        MesaAtiva mesa = mesasAtivas.buscar(mesaId)
                .orElseThrow(() -> new IllegalStateException("Abra a sessão da mesa para mudar a Arena."));
        if (mesa.pausada()) {
            throw new IllegalStateException("A mesa está pausada. O combate fica congelado até a mesa voltar.");
        }
        if (mesa.combate().retratoDe(combateId).isEmpty()) {
            throw new RecursoNaoEncontradoException("Combate não encontrado.");
        }
        return mesa;
    }

    private byte[] ler(InputStream corpo) {
        try {
            return corpo.readNBytes(TAMANHO_MAXIMO_EM_BYTES + 1);
        } catch (IOException e) {
            throw new IllegalArgumentException("Não foi possível ler a imagem enviada.");
        }
    }
}
