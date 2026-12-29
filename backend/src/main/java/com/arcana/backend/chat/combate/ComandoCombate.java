package com.arcana.backend.chat.combate;

import com.arcana.backend.chat.dice.ModoRolagem;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ComandoCombate(
        String combateId,
        String nome,
        List<Long> jogadores,
        List<GrupoDeMonstros> monstros,
        List<String> entradas,
        ModoRolagem modo,
        String entradaId,
        Combate.TipoReacao tipoReacao,
        String descricao,
        Integer x,
        Integer y,
        Integer largura,
        Integer altura,
        Double metrosPorQuadrado,
        Combate.Tamanho tamanho,
        Integer quadradoPx,
        Integer deslocamentoXPx,
        Integer deslocamentoYPx,
        Boolean linhasVisiveis,
        Integer vidaAtual,
        Boolean vidaVisivel,
        String sombra,
        String nevoa,
        String chuva,
        String neve,
        String brasas,
        Integer xDestino,
        Integer yDestino
) {

    public static ComandoCombate vazio() {
        return new ComandoCombate(null, null, null, null, null, null, null, null, null, null, null, null, null,
                null, null, null, null, null, null, null, null, null, null, null, null, null, null, null);
    }

    public Map<Combate.Camada, String> efeitosPintados() {
        Map<Combate.Camada, String> pintados = new EnumMap<>(Combate.Camada.class);
        if (sombra != null) {
            pintados.put(Combate.Camada.SOMBRA, sombra);
        }
        if (nevoa != null) {
            pintados.put(Combate.Camada.NEVOA, nevoa);
        }
        if (chuva != null) {
            pintados.put(Combate.Camada.CHUVA, chuva);
        }
        if (neve != null) {
            pintados.put(Combate.Camada.NEVE, neve);
        }
        if (brasas != null) {
            pintados.put(Combate.Camada.BRASAS, brasas);
        }
        return pintados;
    }

    public record GrupoDeMonstros(Long personagemId, Integer quantidade, String nome, Boolean oculto) {

        public GrupoDeMonstros(Long personagemId, Integer quantidade, String nome) {
            this(personagemId, quantidade, nome, false);
        }

        public boolean ehOculto() {
            return Boolean.TRUE.equals(oculto);
        }
    }
}
