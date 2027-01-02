package com.arcana.backend.config.security;

import com.arcana.backend.config.exception.ContaSuspensaException;
import com.arcana.backend.user.model.Usuario;
import com.arcana.backend.user.repository.UsuarioRepositorie;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Optional;

@Component
public class ContasAutenticaveis {

    private static final DateTimeFormatter FORMATO_DO_PRAZO = DateTimeFormatter.ofPattern("dd/MM/yyyy 'às' HH:mm");

    private final UsuarioRepositorie usuarioRepositorie;
    private final Clock clock;

    public ContasAutenticaveis(UsuarioRepositorie usuarioRepositorie, Clock clock) {
        this.usuarioRepositorie = usuarioRepositorie;
        this.clock = clock;
    }

    public Optional<Usuario> buscarAtiva(Long usuarioId) {
        return usuarioRepositorie.findById(usuarioId)
                .filter(usuario -> !usuario.estaSuspensa(LocalDateTime.now(clock)));
    }

    public void exigirNaoSuspensa(Usuario usuario) {
        if (!usuario.estaSuspensa(LocalDateTime.now(clock))) {
            return;
        }
        String prazo = usuario.getSuspensaAte() == null
                ? "por tempo indeterminado"
                : "até " + FORMATO_DO_PRAZO.format(usuario.getSuspensaAte());
        throw new ContaSuspensaException("Sua conta está suspensa " + prazo + ". Motivo: "
                + usuario.getSuspensaoMotivo() + " Se achar que foi um engano, fale com a equipe do Arcana.");
    }
}
