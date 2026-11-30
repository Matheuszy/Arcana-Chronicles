package com.arcana.backend.user.service;

import com.arcana.backend.character.model.FormatoDeFoto;
import com.arcana.backend.user.dto.response.FotoDePerfilDto;
import com.arcana.backend.user.model.FotoDePerfil;
import com.arcana.backend.user.repository.FotoDePerfilRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.io.InputStream;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Optional;

@Service
public class FotoDePerfilService {

    public static final int TAMANHO_MAXIMO_EM_BYTES = 200 * 1024;

    private final FotoDePerfilRepository fotoRepository;
    private final Clock clock;

    public FotoDePerfilService(FotoDePerfilRepository fotoRepository, Clock clock) {
        this.fotoRepository = fotoRepository;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public Optional<FotoDePerfilDto> buscar(Long usuarioId) {
        return fotoRepository.findById(usuarioId).map(FotoDePerfilDto::from);
    }

    @Transactional
    public void salvar(Long usuarioId, Long usuarioAutenticadoId, InputStream corpo) {
        exigirDono(usuarioId, usuarioAutenticadoId);
        byte[] conteudo = ler(corpo);
        if (conteudo.length == 0) {
            throw new IllegalArgumentException("Envie uma imagem para a foto de perfil.");
        }
        if (conteudo.length > TAMANHO_MAXIMO_EM_BYTES) {
            throw new IllegalArgumentException("A foto deve ter no máximo " + TAMANHO_MAXIMO_EM_BYTES / 1024 + " KB.");
        }
        FormatoDeFoto formato = FormatoDeFoto.detectar(conteudo)
                .orElseThrow(() -> new IllegalArgumentException("A foto deve ser uma imagem WebP, PNG ou JPEG."));
        LocalDateTime agora = LocalDateTime.now(clock);
        FotoDePerfil foto = fotoRepository.findById(usuarioId)
                .map(existente -> {
                    existente.substituir(formato, conteudo, agora);
                    return existente;
                })
                .orElseGet(() -> new FotoDePerfil(usuarioId, formato, conteudo, agora));
        fotoRepository.save(foto);
    }

    @Transactional
    public void remover(Long usuarioId, Long usuarioAutenticadoId) {
        exigirDono(usuarioId, usuarioAutenticadoId);
        fotoRepository.deleteById(usuarioId);
    }

    private void exigirDono(Long usuarioId, Long usuarioAutenticadoId) {
        if (!usuarioId.equals(usuarioAutenticadoId)) {
            throw new AccessDeniedException("Só o dono da conta pode alterar a foto de perfil.");
        }
    }

    private byte[] ler(InputStream corpo) {
        try {
            return corpo.readNBytes(TAMANHO_MAXIMO_EM_BYTES + 1);
        } catch (IOException e) {
            throw new IllegalArgumentException("Não foi possível ler a foto enviada.");
        }
    }
}
