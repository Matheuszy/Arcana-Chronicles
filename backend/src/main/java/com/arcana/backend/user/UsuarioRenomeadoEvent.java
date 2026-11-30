package com.arcana.backend.user;

public record UsuarioRenomeadoEvent(Long usuarioId, String nomeAnterior, String novoNome) {}
