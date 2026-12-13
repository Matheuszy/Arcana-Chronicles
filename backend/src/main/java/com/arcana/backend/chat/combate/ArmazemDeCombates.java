package com.arcana.backend.chat.combate;

import java.util.List;

public interface ArmazemDeCombates {

    ArmazemDeCombates NENHUM = new ArmazemDeCombates() {
        @Override
        public void salvar(Long mesaId, RetratoDoCombate retrato) {}

        @Override
        public void apagar(String combateId) {}

        @Override
        public void apagarDaMesa(Long mesaId) {}

        @Override
        public List<RetratoDoCombate> daMesa(Long mesaId) {
            return List.of();
        }
    };

    void salvar(Long mesaId, RetratoDoCombate retrato);

    void apagar(String combateId);

    void apagarDaMesa(Long mesaId);

    List<RetratoDoCombate> daMesa(Long mesaId);
}
