package com.arcana.backend.painel;

import java.util.List;

public record PaginaDto<T>(List<T> itens, int pagina, int totalPaginas, long total) {

    public static <T> PaginaDto<T> de(List<T> itens, int pagina, int tamanho, long total) {
        int totalPaginas = total == 0 ? 0 : (int) ((total + tamanho - 1) / tamanho);
        return new PaginaDto<>(itens, pagina, totalPaginas, total);
    }
}
