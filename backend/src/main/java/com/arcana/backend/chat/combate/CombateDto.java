package com.arcana.backend.chat.combate;

import com.arcana.backend.character.model.NivelDeCarga;

import java.time.LocalDateTime;
import java.util.Base64;
import java.util.BitSet;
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
        String corDaReguaDoMestre,
        List<EntradaDto> participantes
) {

    public record ArenaDto(int largura, int altura, double metrosPorQuadrado, Combate.Fundo fundo, String sombra,
                           String nevoa, String chuva, String neve, String brasas, boolean mapaEmPreparo) {

        static ArenaDto de(Combate combate) {
            Map<Combate.Camada, BitSet> efeitos = combate.getEfeitos();
            return new ArenaDto(combate.getLarguraDaArena(), combate.getAlturaDaArena(), combate.getMetrosPorQuadrado(),
                    combate.getFundo(), celulas(efeitos.get(Combate.Camada.SOMBRA)),
                    celulas(efeitos.get(Combate.Camada.NEVOA)), celulas(efeitos.get(Combate.Camada.CHUVA)),
                    celulas(efeitos.get(Combate.Camada.NEVE)), celulas(efeitos.get(Combate.Camada.BRASAS)),
                    combate.mapaEmPreparo());
        }

        ArenaDto vistaPelosJogadores() {
            return mapaEmPreparo
                    ? new ArenaDto(largura, altura, metrosPorQuadrado, null, "", "", "", "", "", true)
                    : this;
        }

        static String celulas(BitSet celulas) {
            return Base64.getEncoder().encodeToString(celulas.toByteArray());
        }
    }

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
            boolean naSombra,
            NivelDeCarga carga,
            String corDaRegua,
            LocalDateTime fotoAtualizadaEm
    ) {

        EntradaDto comFoto(Map<Long, LocalDateTime> fotos) {
            LocalDateTime foto = personagemId == null ? null : fotos.get(personagemId);
            return new EntradaDto(id, tipo, controladorId, personagemId, grupo, nomeJogador, nomePersonagem,
                    aguardandoRolagem, rerolagemLiberada, aguardandoFimDoTurno, oculto, reacaoUsada, reacaoAberta,
                    iniciativa, x, y, tamanho, categoria, vida, vidaVisivel, naSombra, carga, corDaRegua, foto);
        }

        EntradaDto comVida(VidaDto vidaVista) {
            return new EntradaDto(id, tipo, controladorId, personagemId, grupo, nomeJogador, nomePersonagem,
                    aguardandoRolagem, rerolagemLiberada, aguardandoFimDoTurno, oculto, reacaoUsada, reacaoAberta,
                    iniciativa, x, y, tamanho, categoria, vidaVista, vidaVisivel, naSombra, carga, corDaRegua,
                    fotoAtualizadaEm);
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

        boolean escondidaDosJogadores(boolean mapaEmPreparo) {
            return oculto || (tipo == Combate.TipoEntrada.MONSTRO && (naSombra || mapaEmPreparo));
        }

        static EntradaDto de(Combate combate, Combate.Entrada entrada) {
            return new EntradaDto(entrada.getId(), entrada.getTipo(), entrada.getControladorId(),
                    entrada.getPersonagemId(), entrada.getGrupo(), entrada.getNomeJogador(),
                    entrada.getNomePersonagem(), entrada.aguardandoRolagem(), entrada.isRerolagemLiberada(),
                    entrada.isAguardandoFimDoTurno(), entrada.isOculto(), entrada.isReacaoUsada(),
                    entrada.getReacaoAberta(), entrada.getIniciativa(),
                    entrada.getPosicao() == null ? null : entrada.getPosicao().x(),
                    entrada.getPosicao() == null ? null : entrada.getPosicao().y(),
                    entrada.getTamanho(), entrada.getCategoria(), VidaDto.completa(entrada.getVida()),
                    entrada.isVidaVisivel(), combate.cobertaPelaSombra(entrada), entrada.getCarga(),
                    entrada.getCorDaRegua(), null);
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
                ArenaDto.de(combate),
                Combate.COR_DA_REGUA_DO_MESTRE,
                combate.entradasEmOrdem().stream().map(entrada -> EntradaDto.de(combate, entrada)).toList());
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
                completo.arena().vistaPelosJogadores(),
                completo.corDaReguaDoMestre(),
                completo.participantes().stream()
                        .filter(entrada -> !entrada.escondidaDosJogadores(completo.arena().mapaEmPreparo()))
                        .map(entrada -> entrada.vistaPor(jogadorId))
                        .toList());
    }

    public CombateDto comFotos(Map<Long, LocalDateTime> fotos) {
        return new CombateDto(id, nome, fase, rodada, turnoDe, controladorDoTurno, turnoOculto, arena,
                corDaReguaDoMestre,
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
