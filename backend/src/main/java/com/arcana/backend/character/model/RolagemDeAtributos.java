package com.arcana.backend.character.model;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

public record RolagemDeAtributos(List<List<Integer>> dadosPorAtributo) {

    public static final int DADOS_POR_ATRIBUTO = 4;
    public static final int VALOR_MINIMO = 8;
    public static final String EXPRESSAO = "6×4d6, descarta o menor, mínimo " + VALOR_MINIMO;

    private static final List<Atributo> ORDEM = List.of(Atributo.values());

    public RolagemDeAtributos {
        if (dadosPorAtributo == null || dadosPorAtributo.size() != ORDEM.size()
                || dadosPorAtributo.stream().anyMatch(RolagemDeAtributos::dadosInvalidos)) {
            throw new IllegalArgumentException("Cada rolagem de atributos tem 4 dados de 1 a 6 para cada um dos 6 atributos.");
        }
        dadosPorAtributo = dadosPorAtributo.stream().map(List::copyOf).toList();
    }

    private static boolean dadosInvalidos(List<Integer> dados) {
        return dados == null || dados.size() != DADOS_POR_ATRIBUTO
                || dados.stream().anyMatch(dado -> dado == null || dado < 1 || dado > 6);
    }

    public static int valor(List<Integer> dados) {
        int soma = dados.stream()
                .sorted(Comparator.reverseOrder())
                .limit(DADOS_POR_ATRIBUTO - 1L)
                .mapToInt(Integer::intValue)
                .sum();
        return Math.max(VALOR_MINIMO, soma);
    }

    public List<Integer> valores() {
        return dadosPorAtributo.stream().map(RolagemDeAtributos::valor).toList();
    }

    public String descricao(int numero) {
        List<Integer> valores = valores();
        return "Rolagem " + numero + ": " + IntStream.range(0, ORDEM.size())
                .mapToObj(i -> ORDEM.get(i).getNome().substring(0, 3) + " " + valores.get(i))
                .collect(Collectors.joining(" · "));
    }

    public RolagemDeFicha registro(Personagem personagem, int numero, LocalDateTime em) {
        String resultados = dadosPorAtributo.stream()
                .flatMap(List::stream)
                .map(String::valueOf)
                .collect(Collectors.joining(","));
        int total = valores().stream().mapToInt(Integer::intValue).sum();
        return new RolagemDeFicha(personagem, TipoRolagemFicha.ATRIBUTOS, descricao(numero), EXPRESSAO, resultados,
                total, em);
    }
}
