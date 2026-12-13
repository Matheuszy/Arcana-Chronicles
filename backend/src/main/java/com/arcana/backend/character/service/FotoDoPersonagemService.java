package com.arcana.backend.character.service;

import com.arcana.backend.character.FotoDoPersonagemDto;
import com.arcana.backend.character.model.FormatoDeFoto;
import com.arcana.backend.character.model.FotoDoPersonagem;
import com.arcana.backend.character.repository.FotoDoPersonagemRepository;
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
public class FotoDoPersonagemService {

    public static final int TAMANHO_MAXIMO_EM_BYTES = 200 * 1024;

    private final FotoDoPersonagemRepository fotoRepository;
    private final PersonagemService personagemService;
    private final Clock clock;

    public FotoDoPersonagemService(FotoDoPersonagemRepository fotoRepository, PersonagemService personagemService,
                                   Clock clock) {
        this.fotoRepository = fotoRepository;
        this.personagemService = personagemService;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public Optional<FotoDoPersonagemDto> buscar(Long personagemId, Long ownerId) {
        personagemService.findAndValidateOwner(personagemId, ownerId);
        return buscarDePersonagem(personagemId);
    }

    @Transactional(readOnly = true)
    public Optional<FotoDoPersonagemDto> buscarDePersonagem(Long personagemId) {
        return fotoRepository.findById(personagemId).map(FotoDoPersonagemDto::from);
    }

    @Transactional(readOnly = true)
    public Map<Long, LocalDateTime> atualizacoes(Collection<Long> personagemIds) {
        if (personagemIds.isEmpty()) {
            return Map.of();
        }
        return fotoRepository.buscarAtualizacoes(personagemIds).stream()
                .collect(Collectors.toMap(
                        FotoDoPersonagemRepository.AtualizacaoDeFoto::getPersonagemId,
                        FotoDoPersonagemRepository.AtualizacaoDeFoto::getAtualizadaEm));
    }

    @Transactional
    public void salvar(Long personagemId, Long ownerId, InputStream corpo) {
        personagemService.findAndValidateOwner(personagemId, ownerId);
        byte[] conteudo = ler(corpo);
        if (conteudo.length == 0) {
            throw new IllegalArgumentException("Envie uma imagem para a foto do personagem.");
        }
        if (conteudo.length > TAMANHO_MAXIMO_EM_BYTES) {
            throw new IllegalArgumentException("A foto deve ter no máximo " + TAMANHO_MAXIMO_EM_BYTES / 1024 + " KB.");
        }
        FormatoDeFoto formato = FormatoDeFoto.detectar(conteudo)
                .orElseThrow(() -> new IllegalArgumentException("A foto deve ser uma imagem WebP, PNG ou JPEG."));
        LocalDateTime agora = LocalDateTime.now(clock);
        FotoDoPersonagem foto = fotoRepository.findById(personagemId)
                .map(existente -> {
                    existente.substituir(formato, conteudo, agora);
                    return existente;
                })
                .orElseGet(() -> new FotoDoPersonagem(personagemId, formato, conteudo, agora));
        fotoRepository.save(foto);
    }

    @Transactional
    public void remover(Long personagemId, Long ownerId) {
        personagemService.findAndValidateOwner(personagemId, ownerId);
        fotoRepository.deleteById(personagemId);
    }

    private byte[] ler(InputStream corpo) {
        try {
            return corpo.readNBytes(TAMANHO_MAXIMO_EM_BYTES + 1);
        } catch (IOException e) {
            throw new IllegalArgumentException("Não foi possível ler a foto enviada.");
        }
    }
}
