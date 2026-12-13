package com.arcana.backend.character.service;

import com.arcana.backend.character.CargaDaFichaAlteradaEvent;
import com.arcana.backend.character.VidaDaFichaAlteradaEvent;
import com.arcana.backend.character.model.NivelDeCarga;
import com.arcana.backend.character.model.Personagem;
import com.arcana.backend.table.model.Mesa;
import com.arcana.backend.table.repository.MesaRepository;
import org.springframework.context.ApplicationEventPublisher;

import java.util.Objects;

final class AvisosDaFicha {

    record Estado(Integer vidaAtual, Integer vidaMaxima, NivelDeCarga carga) {

        static Estado de(Personagem personagem) {
            return new Estado(personagem.getHpCurrent(), personagem.getHpMax(), personagem.calcularCarga().nivel());
        }
    }

    private final ApplicationEventPublisher eventos;
    private final MesaRepository mesaRepository;

    AvisosDaFicha(ApplicationEventPublisher eventos, MesaRepository mesaRepository) {
        this.eventos = eventos;
        this.mesaRepository = mesaRepository;
    }

    void avisarMudancas(Personagem salvo, Estado antes) {
        Estado depois = Estado.de(salvo);
        if (depois.vidaAtual() != null && depois.vidaMaxima() != null
                && (!Objects.equals(antes.vidaAtual(), depois.vidaAtual())
                || !Objects.equals(antes.vidaMaxima(), depois.vidaMaxima()))) {
            eventos.publishEvent(new VidaDaFichaAlteradaEvent(salvo.getId(), depois.vidaAtual(), depois.vidaMaxima()));
        }
        if (antes.carga() != depois.carga()) {
            eventos.publishEvent(new CargaDaFichaAlteradaEvent(salvo.getId(), salvo.getName(), depois.carga(),
                    mesaRepository.findByParticipantsCharacterId(salvo.getId()).stream().map(Mesa::getId).toList()));
        }
    }
}
