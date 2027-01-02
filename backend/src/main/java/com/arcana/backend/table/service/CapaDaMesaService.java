package com.arcana.backend.table.service;

import com.arcana.backend.character.model.FormatoDeFoto;
import com.arcana.backend.chat.combate.DimensoesDaImagem;
import com.arcana.backend.config.exception.RecursoNaoEncontradoException;
import com.arcana.backend.table.CapaDaMesaDto;
import com.arcana.backend.table.EstadoDaCapa;
import com.arcana.backend.table.model.CapaDaMesa;
import com.arcana.backend.table.model.Mesa;
import com.arcana.backend.table.repository.CapaDaMesaRepository;
import com.arcana.backend.table.repository.MesaRepository;
import com.arcana.backend.user.model.Usuario;
import com.arcana.backend.user.service.AcessoRoot;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.io.InputStream;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class CapaDaMesaService {

    public static final int TAMANHO_MAXIMO_EM_BYTES = 800 * 1024;
    public static final int LARGURA_MINIMA_EM_PX = 300;
    public static final int LARGURA_MAXIMA_EM_PX = 1600;
    public static final int ALTURA_MINIMA_EM_PX = 450;
    public static final int ALTURA_MAXIMA_EM_PX = 2400;
    public static final double PROPORCAO_MINIMA = 0.6;
    public static final double PROPORCAO_MAXIMA = 0.75;

    private final CapaDaMesaRepository capaRepository;
    private final MesaRepository mesaRepository;
    private final AcessoRoot acessoRoot;
    private final Clock clock;

    public CapaDaMesaService(CapaDaMesaRepository capaRepository, MesaRepository mesaRepository,
                             AcessoRoot acessoRoot, Clock clock) {
        this.capaRepository = capaRepository;
        this.mesaRepository = mesaRepository;
        this.acessoRoot = acessoRoot;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public Optional<CapaDaMesaDto> buscar(Long mesaId, Usuario usuario) {
        Mesa mesa = exigirMesa(mesaId);
        boolean podeVerOculta = mesa.getMasterId().equals(usuario.getId()) || acessoRoot.ehRoot(usuario);
        return capaRepository.findById(mesaId)
                .filter(capa -> !capa.isOcultaPorDenuncia() || podeVerOculta)
                .map(CapaDaMesaDto::from);
    }

    @Transactional(readOnly = true)
    public Map<Long, EstadoDaCapa> estados(Collection<Long> mesaIds) {
        if (mesaIds.isEmpty()) {
            return Map.of();
        }
        return capaRepository.buscarAtualizacoes(mesaIds).stream()
                .collect(Collectors.toMap(
                        CapaDaMesaRepository.AtualizacaoDeCapa::getMesaId,
                        capa -> new EstadoDaCapa(capa.getAtualizadaEm(), Boolean.TRUE.equals(capa.getOcultaPorDenuncia()))));
    }

    @Transactional
    public void salvar(Long mesaId, Long usuarioId, InputStream corpo) {
        exigirMestre(mesaId, usuarioId);
        byte[] conteudo = ler(corpo);
        if (conteudo.length == 0) {
            throw new IllegalArgumentException("Envie uma imagem para a capa da mesa.");
        }
        if (conteudo.length > TAMANHO_MAXIMO_EM_BYTES) {
            throw new IllegalArgumentException(
                    "A capa deve ter no máximo " + TAMANHO_MAXIMO_EM_BYTES / 1024 + " KB.");
        }
        FormatoDeFoto formato = FormatoDeFoto.detectar(conteudo)
                .orElseThrow(() -> new IllegalArgumentException("A capa deve ser uma imagem WebP, PNG ou JPEG."));
        DimensoesDaImagem dimensoes = DimensoesDaImagem.ler(conteudo)
                .orElseThrow(() -> new IllegalArgumentException("Não foi possível ler o tamanho da imagem."));
        validarDimensoes(dimensoes);
        LocalDateTime agora = LocalDateTime.now(clock);
        CapaDaMesa capa = capaRepository.findById(mesaId)
                .map(existente -> {
                    existente.substituir(formato, conteudo, dimensoes.largura(), dimensoes.altura(), agora);
                    return existente;
                })
                .orElseGet(() -> new CapaDaMesa(mesaId, formato, conteudo, dimensoes.largura(),
                        dimensoes.altura(), agora));
        capaRepository.save(capa);
    }

    @Transactional
    public void remover(Long mesaId, Long usuarioId) {
        exigirMestre(mesaId, usuarioId);
        capaRepository.deleteById(mesaId);
    }

    @Transactional
    public LocalDateTime ocultarPorDenuncia(Long mesaId, Long denuncianteId) {
        Mesa mesa = exigirMesa(mesaId);
        if (mesa.getMasterId().equals(denuncianteId)) {
            throw new IllegalArgumentException("Você não pode denunciar a capa da sua própria mesa.");
        }
        CapaDaMesa capa = capaRepository.findById(mesaId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Esta mesa não tem capa."));
        capa.ocultarPorDenuncia();
        capaRepository.save(capa);
        return capa.getAtualizadaEm();
    }

    @Transactional
    public void liberarAposAnalise(Long mesaId) {
        capaRepository.findById(mesaId).ifPresent(capa -> {
            capa.liberar();
            capaRepository.save(capa);
        });
    }

    @Transactional
    public void removerAposAnalise(Long mesaId) {
        capaRepository.findById(mesaId).ifPresent(capaRepository::delete);
    }

    private void validarDimensoes(DimensoesDaImagem dimensoes) {
        int largura = dimensoes.largura();
        int altura = dimensoes.altura();
        if (largura < LARGURA_MINIMA_EM_PX || altura < ALTURA_MINIMA_EM_PX) {
            throw new IllegalArgumentException("A capa deve ter pelo menos "
                    + LARGURA_MINIMA_EM_PX + " x " + ALTURA_MINIMA_EM_PX + " pixels.");
        }
        if (largura > LARGURA_MAXIMA_EM_PX || altura > ALTURA_MAXIMA_EM_PX) {
            throw new IllegalArgumentException("A capa deve ter no máximo "
                    + LARGURA_MAXIMA_EM_PX + " x " + ALTURA_MAXIMA_EM_PX + " pixels.");
        }
        double proporcao = (double) largura / altura;
        if (proporcao < PROPORCAO_MINIMA || proporcao > PROPORCAO_MAXIMA) {
            throw new IllegalArgumentException("A capa deve ser em pé, na proporção de um pôster (2:3).");
        }
    }

    private Mesa exigirMesa(Long mesaId) {
        return mesaRepository.findById(mesaId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Mesa não encontrada."));
    }

    private void exigirMestre(Long mesaId, Long usuarioId) {
        if (!exigirMesa(mesaId).getMasterId().equals(usuarioId)) {
            throw new AccessDeniedException("Apenas o mestre da mesa pode mudar a capa.");
        }
    }

    private byte[] ler(InputStream corpo) {
        try {
            return corpo.readNBytes(TAMANHO_MAXIMO_EM_BYTES + 1);
        } catch (IOException e) {
            throw new IllegalArgumentException("Não foi possível ler a imagem enviada.");
        }
    }
}
