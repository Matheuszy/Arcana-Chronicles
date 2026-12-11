package com.arcana.backend.chat.combate;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Stream;

public record CombateDto(
        String id,
        String nome,
        Combate.Fase fase,
        int rodada,
        String turnoDe,
        Long controladorDoTurno,
        boolean turnoOculto,
        ArenaDto arena,
        List<EntradaDto> participantes
) {

    public record ArenaDto(int largura, int altura, double metrosPorQuadrado, Combate.Fundo fundo) {}

    public record VidaDto(Integer atual, Integer maxima, int percentual) {

        static VidaDto completa(Combate.Vida vida) {
            return vida == null ? null : new VidaDto(vida.atual(), vida.maxima(), vida.percentual());
        }

        VidaDto semNumeros() {
            return new VidaDto(null, null, percentual);
        }
    }

    public record EntradaDto(
            String id,
            Combate.TipoEntrada tipo,
            Long controladorId,
            Long personagemId,
            String grupo,
            String nomeJogador,
            String nomePersonagem,
            boolean aguardandoRolagem,
            boolean rerolagemLiberada,
            boolean aguardandoFimDoTurno,
            boolean oculto,
            boolean reacaoUsada,
            Combate.Reacao reacaoAberta,
            Iniciativa iniciativa,
            Integer x,
            Integer y,
            Combate.Tamanho tamanho,
            Combate.Categoria categoria,
            VidaDto vida,
            boolean vidaVisivel,
            LocalDateTime fotoAtualizadaEm
    ) {

        EntradaDto comFoto(Map<Long, LocalDateTime> fotos) {
            LocalDateTime foto = personagemId == null ? null : fotos.get(personagemId);
            return new EntradaDto(id, tipo, controladorId, personagemId, grupo, nomeJogador, nomePersonagem,
                    aguardandoRolagem, rerolagemLiberada, aguardandoFimDoTurno, oculto, reacaoUsada, reacaoAberta,
                    iniciativa, x, y, tamanho, categoria, vida, vidaVisivel, foto);
        }

        EntradaDto comVida(VidaDto vidaVista) {
            return new EntradaDto(id, tipo, controladorId, personagemId, grupo, nomeJogador, nomePersonagem,
                    aguardandoRolagem, rerolagemLiberada, aguardandoFimDoTurno, oculto, reacaoUsada, reacaoAberta,
                    iniciativa, x, y, tamanho, categoria, vidaVista, vidaVisivel, fotoAtualizadaEm);
        }

        EntradaDto vistaPor(Long jogadorId) {
            if (vida == null) {
                return this;
            }
            if (tipo == Combate.TipoEntrada.JOGADOR) {
                return controladorId.equals(jogadorId) ? this : comVida(vida.semNumeros());
            }
            return comVida(vidaVisivel ? vida.semNumeros() : null);
        }

        static EntradaDto de(Combate.Entrada entrada) {
            return new EntradaDto(entrada.getId(), entrada.getTipo(), entrada.getControladorId(),
                    entrada.getPersonagemId(), entrada.getGrupo(), entrada.getNomeJogador(),
                    entrada.getNomePersonagem(), entrada.aguardandoRolagem(), entrada.isRerolagemLiberada(),
                    entrada.isAguardandoFimDoTurno(), entrada.isOculto(), entrada.isReacaoUsada(),
                    entrada.getReacaoAberta(), entrada.getIniciativa(),
                    entrada.getPosicao() == null ? null : entrada.getPosicao().x(),
                    entrada.getPosicao() == null ? null : entrada.getPosicao().y(),
                    entrada.getTamanho(), entrada.getCategoria(), VidaDto.completa(entrada.getVida()),
                    entrada.isVidaVisivel(), null);
        }
    }

    public static CombateDto de(Combate combate) {
        return new CombateDto(
                combate.getId(),
                combate.getNome(),
                combate.getFase(),
                combate.getRodada(),
                combate.idDoTurno(),
                combate.controladorDoTurno(),
                combate.turnoOculto(),
                new ArenaDto(combate.getLarguraDaArena(), combate.getAlturaDaArena(), combate.getMetrosPorQuadrado(),
                        combate.getFundo()),
                combate.entradasEmOrdem().stream().map(EntradaDto::de).toList());
    }

    public static CombateDto paraJogador(Combate combate, Long jogadorId) {
        return paraJogador(de(combate), jogadorId);
    }

    public static CombateDto paraJogador(CombateDto completo, Long jogadorId) {
        return new CombateDto(
                completo.id(),
                completo.nome(),
                completo.fase(),
                completo.rodada(),
                completo.turnoOculto() ? null : completo.turnoDe(),
                completo.controladorDoTurno(),
                completo.turnoOculto(),
                completo.arena(),
                completo.participantes().stream()
                        .filter(entrada -> !entrada.oculto())
                        .map(entrada -> entrada.vistaPor(jogadorId))
                        .toList());
    }

    public CombateDto comFotos(Map<Long, LocalDateTime> fotos) {
        return new CombateDto(id, nome, fase, rodada, turnoDe, controladorDoTurno, turnoOculto, arena,
                participantes.stream().map(entrada -> entrada.comFoto(fotos)).toList());
    }

    public Stream<Long> personagens() {
        return participantes.stream().map(EntradaDto::personagemId).filter(Objects::nonNull);
    }

    public boolean temJogador(Long jogadorId) {
        String entradaId = Combate.idDoJogador(jogadorId);
        return participantes.stream()
                .anyMatch(entrada -> entrada.tipo() == Combate.TipoEntrada.JOGADOR && entrada.id().equals(entradaId));
    }
}
