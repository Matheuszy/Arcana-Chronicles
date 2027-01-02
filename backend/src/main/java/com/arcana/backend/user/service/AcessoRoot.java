package com.arcana.backend.user.service;

import com.arcana.backend.config.exception.RecursoNaoEncontradoException;
import com.arcana.backend.user.model.Usuario;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class AcessoRoot {

    private final Set<String> usernamesRoot;

    public AcessoRoot(@Value("${arcana.roots:}") String usernamesRoot) {
        this.usernamesRoot = Arrays.stream(usernamesRoot.split(","))
                .map(String::trim)
                .filter(username -> !username.isEmpty())
                .collect(Collectors.toUnmodifiableSet());
    }

    public boolean ehRoot(Usuario usuario) {
        return usuario != null && usuario.getUsername() != null && usernamesRoot.contains(usuario.getUsername());
    }

    public void exigirRoot(Usuario usuario) {
        if (!ehRoot(usuario)) {
            throw new RecursoNaoEncontradoException("Recurso não encontrado.");
        }
    }
}
