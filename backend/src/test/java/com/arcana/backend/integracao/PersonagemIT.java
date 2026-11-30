package com.arcana.backend.integracao;

import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class PersonagemIT extends IntegracaoTest {

    @Test
    void devePermitirAoDonoCriarConsultarEditarERemoverFicha() throws Exception {
        Conta dono = registrar("JOGADOR");
        Long id = criarPersonagem(dono, "PLAYER");

        getComo(dono.token(), "/api/characters/" + id)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.kind").value("PLAYER"));

        Map<String, Object> editada = new HashMap<>(fichaDoTipo("PLAYER"));
        editada.put("name", "Thorn Reforjado");
        editada.put("classes", List.of(Map.of("classe", "Guerreiro", "nivel", 5)));
        editada.put("vidaTemporaria", 7);
        editada.put("deslocamento", 12);
        editada.put("inspiracao", true);
        editada.put("sucessosContraMorte", 2);
        editada.put("falhasContraMorte", 1);
        editada.put("idiomas", List.of("Comum", "Anão"));
        editada.put("proficienciasArmas", List.of("Machados"));
        editada.put("antecedente", "Artesão de guilda");
        editada.put("ideais", "Comunidade");
        editada.put("skills", Map.of("percepcao", 2));
        editada.put("deslocamentosAdicionais", List.of(
                Map.of("tipo", "VOO", "metros", 18, "origem", "Asas", "temporario", false)));
        putComo(dono.token(), "/api/characters/" + id, editada)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Thorn Reforjado"))
                .andExpect(jsonPath("$.level").value(5))
                .andExpect(jsonPath("$.vidaTemporaria").value(7))
                .andExpect(jsonPath("$.deslocamento").value(12))
                .andExpect(jsonPath("$.inspiracao").value(true))
                .andExpect(jsonPath("$.sucessosContraMorte").value(2))
                .andExpect(jsonPath("$.falhasContraMorte").value(1))
                .andExpect(jsonPath("$.idiomas[1]").value("Anão"))
                .andExpect(jsonPath("$.proficienciasArmas[0]").value("Machados"))
                .andExpect(jsonPath("$.proficienciasArmaduras").isEmpty())
                .andExpect(jsonPath("$.antecedente").value("Artesão de guilda"))
                .andExpect(jsonPath("$.ideais").value("Comunidade"))
                .andExpect(jsonPath("$.percepcaoPassiva").value(12))
                .andExpect(jsonPath("$.deslocamentosAdicionais[0].tipo").value("VOO"))
                .andExpect(jsonPath("$.deslocamentosAdicionais[0].metros").value(18));

        deleteComo(dono.token(), "/api/characters/" + id).andExpect(status().isNoContent());
        getComo(dono.token(), "/api/characters/" + id).andExpect(status().isNotFound());
    }

    @Test
    void devePermitirApenasAoDonoAjustarACaAdicional() throws Exception {
        Conta dono = registrar("JOGADOR");
        Long id = criarPersonagem(dono, "PLAYER");
        String url = "/api/characters/" + id + "/ca-adicional";

        patchComo(dono.token(), url, Map.of("valor", 2))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.caAdicional").value(2))
                .andExpect(jsonPath("$.classeArmaduraTotal").value(14));
        patchComo(registrar("JOGADOR").token(), url, Map.of("valor", 3)).andExpect(status().isForbidden());
        patchComo(dono.token(), url, Map.of("valor", 21)).andExpect(status().isBadRequest());
    }

    @Test
    void devePersistirTruquesMagiasEEspacosDeMagiaRestantes() throws Exception {
        Conta dono = registrar("JOGADOR");
        Long id = criarPersonagem(dono, "PLAYER");

        Map<String, Object> ficha = new HashMap<>(fichaDoTipo("PLAYER"));
        ficha.put("spells", List.of(
                Map.of("name", "Raio de Fogo", "level", 0),
                Map.of("name", "Bola de Fogo", "level", 3)));
        ficha.put("spellSlots", Map.of("3", 3));
        ficha.put("spellSlotsCurrent", Map.of("3", 1));
        ficha.put("habilidades", List.of(Map.of("nome", "Surto de Ação", "descricao", "Uma ação extra por descanso")));
        putComo(dono.token(), "/api/characters/" + id, ficha).andExpect(status().isOk());

        getComo(dono.token(), "/api/characters/" + id)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.spells", hasSize(2)))
                .andExpect(jsonPath("$.spellSlots.3").value(3))
                .andExpect(jsonPath("$.spellSlotsCurrent.3").value(1))
                .andExpect(jsonPath("$.habilidades[0].nome").value("Surto de Ação"))
                .andExpect(jsonPath("$.habilidades[0].descricao").value("Uma ação extra por descanso"));

        ficha.put("spellSlots", Map.of("1", 2));
        putComo(dono.token(), "/api/characters/" + id, ficha).andExpect(status().isBadRequest());
    }

    @Test
    void deveImpedirOutroUsuarioDeVerEditarOuRemoverAFicha() throws Exception {
        Conta dono = registrar("JOGADOR");
        Conta intruso = registrar("JOGADOR");
        Long id = criarPersonagem(dono, "PLAYER");

        getComo(intruso.token(), "/api/characters/" + id).andExpect(status().isForbidden());
        putComo(intruso.token(), "/api/characters/" + id, fichaDoTipo("PLAYER")).andExpect(status().isForbidden());
        deleteComo(intruso.token(), "/api/characters/" + id).andExpect(status().isForbidden());

        getComo(dono.token(), "/api/characters/" + id).andExpect(status().isOk());
    }

    @Test
    void deveListarApenasAsFichasDoUsuarioComFiltroPorTipo() throws Exception {
        Conta mestre = registrar("MESTRE");
        Conta outro = registrar("MESTRE");
        criarPersonagem(mestre, "MONSTER");
        criarPersonagem(mestre, "BOSS");
        criarPersonagem(mestre, "BOSS");
        criarPersonagem(outro, "BOSS");

        getComo(mestre.token(), "/api/characters")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)));
        getComo(mestre.token(), "/api/characters?kind=BOSS")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[*].kind", everyItem(is("BOSS"))));
    }

    @Test
    void deveRecusarFichaComAtributoForaDoLimite() throws Exception {
        Conta dono = registrar("JOGADOR");
        Map<String, Object> ficha = new HashMap<>(fichaDoTipo("PLAYER"));
        ficha.put("attributes", Map.of(
                "forca", 25, "destreza", 10, "constituicao", 10,
                "inteligencia", 10, "sabedoria", 10, "carisma", 10));

        postComo(dono.token(), "/api/characters", ficha)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Dados inválidos."));
    }

    @Test
    void deveRecusarTipoDeFichaInexistente() throws Exception {
        Conta dono = registrar("JOGADOR");
        Map<String, Object> ficha = new HashMap<>(fichaDoTipo("PLAYER"));
        ficha.put("kind", "DRAGAO");

        postComo(dono.token(), "/api/characters", ficha).andExpect(status().isBadRequest());
    }

    @Test
    void devePermitirFichasDeQualquerTipoComQualquerPapelETravarOTipoDasFichasEmMesa() throws Exception {
        Conta mestre = registrar("MESTRE");
        Long mesaId = criarMesa(mestre);
        JogadorNaMesa jogador = jogadorAceitoNaMesa(mestre, mesaId);

        Long npcDoJogador = criarPersonagem(jogador.conta(), "MONSTER");
        Long fichaDeJogadorDoMestre = criarPersonagem(mestre, "PLAYER");
        getComo(jogador.conta().token(), "/api/characters")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].kind", containsInAnyOrder("PLAYER", "MONSTER")));

        putComo(jogador.conta().token(), "/api/characters/" + npcDoJogador, fichaDoTipo("PLAYER"))
                .andExpect(status().isOk());
        putComo(jogador.conta().token(), "/api/characters/" + jogador.personagemId(), fichaDoTipo("BOSS"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Esta ficha está em uma mesa. Tire-a da mesa antes de mudar o tipo."));
        putComo(jogador.conta().token(), "/api/characters/" + jogador.personagemId(), fichaDoTipo("PLAYER"))
                .andExpect(status().isOk());

        postComo(mestre.token(), "/api/tables/" + mesaId + "/npcs/" + fichaDeJogadorDoMestre, null)
                .andExpect(status().isBadRequest());
        Long npc = criarPersonagem(mestre, "BOSS");
        postComo(mestre.token(), "/api/tables/" + mesaId + "/npcs/" + npc, null).andExpect(status().isOk());
        putComo(mestre.token(), "/api/characters/" + npc, fichaDoTipo("PLAYER")).andExpect(status().isConflict());
    }

    @Test
    void devePermitirEditarFichaAntigaForaDaRegraSemTrocarOTipo() throws Exception {
        Conta mestre = registrar("MESTRE");
        Long fichaAntiga = criarFichaAntigaForaDaRegra(mestre, true, "PLAYER");

        Map<String, Object> editada = new HashMap<>(fichaDoTipo("PLAYER"));
        editada.put("name", "Herói Antigo");
        putComo(mestre.token(), "/api/characters/" + fichaAntiga, editada)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.kind").value("PLAYER"));
    }

    @Test
    void deveGravarClassesItensEProficiencias() throws Exception {
        Conta dono = registrar("JOGADOR");
        Map<String, Object> ficha = new HashMap<>(fichaDoTipo("PLAYER"));
        ficha.put("classes", List.of(
                Map.of("classe", "Ladino", "subclasse", "Assassino", "nivel", 4),
                Map.of("classe", "Mago de Sangue", "nivel", 2)));
        ficha.put("proficiencyBonus", 3);
        ficha.put("savingThrows", Map.of("destreza", 3, "inteligencia", 3));
        ficha.put("skills", Map.of("furtividade", 6, "persuasao", 3));
        ficha.put("items", List.of(Map.of("nome", "Ferramentas de ladrão"), Map.of("nome", "Corda de 15 m")));

        Long id = corpo(postComo(dono.token(), "/api/characters", ficha).andExpect(status().isCreated()))
                .get("id").asLong();

        getComo(dono.token(), "/api/characters/" + id)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.classes[0].classe").value("Ladino"))
                .andExpect(jsonPath("$.classes[0].subclasse").value("Assassino"))
                .andExpect(jsonPath("$.classes[0].nivel").value(4))
                .andExpect(jsonPath("$.classes[1].classe").value("Mago de Sangue"))
                .andExpect(jsonPath("$.classes[1].subclasse").doesNotExist())
                .andExpect(jsonPath("$.level").value(6))
                .andExpect(jsonPath("$.proficiencyBonus").value(3))
                .andExpect(jsonPath("$.savingThrows.destreza").value(3))
                .andExpect(jsonPath("$.savingThrows.inteligencia").value(3))
                .andExpect(jsonPath("$.savingThrows.forca").doesNotExist())
                .andExpect(jsonPath("$.skills.furtividade").value(6))
                .andExpect(jsonPath("$.skills.persuasao").value(3))
                .andExpect(jsonPath("$.items[*].nome", contains("Ferramentas de ladrão", "Corda de 15 m")));
    }

    @Test
    void deveGravarRacaAlinhamentoEHabilidadesDeRaca() throws Exception {
        Conta dono = registrar("JOGADOR");
        Map<String, Object> ficha = new HashMap<>(fichaDoTipo("PLAYER"));
        ficha.put("raca", "Meio-elfo");
        ficha.put("alinhamento", "Caótico e Bom");
        ficha.put("habilidadesRaca", List.of(Map.of("nome", "Ancestral feérico", "descricao", "Vantagem contra encantamento")));
        ficha.put("talentos", List.of(Map.of("nome", "Sentinela", "descricao", "Ataque de oportunidade ao sair do alcance")));

        Long id = corpo(postComo(dono.token(), "/api/characters", ficha).andExpect(status().isCreated()))
                .get("id").asLong();

        getComo(dono.token(), "/api/characters/" + id)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.raca").value("Meio-elfo"))
                .andExpect(jsonPath("$.alinhamento").value("Caótico e Bom"))
                .andExpect(jsonPath("$.habilidadesRaca[0].nome").value("Ancestral feérico"))
                .andExpect(jsonPath("$.habilidadesRaca[0].descricao").value("Vantagem contra encantamento"))
                .andExpect(jsonPath("$.talentos[0].nome").value("Sentinela"))
                .andExpect(jsonPath("$.talentos[0].descricao").value("Ataque de oportunidade ao sair do alcance"));
    }

    @Test
    void deveRecusarHabilidadeSemNomeOuComDescricaoLongaDemais() throws Exception {
        Conta dono = registrar("JOGADOR");
        Map<String, Object> ficha = new HashMap<>(fichaDoTipo("PLAYER"));
        ficha.put("habilidades", List.of(Map.of("nome", " ", "descricao", "Sem nome")));
        postComo(dono.token(), "/api/characters", ficha).andExpect(status().isBadRequest());

        ficha.put("habilidades", List.of(Map.of("nome", "Fúria", "descricao", "x".repeat(1001))));
        postComo(dono.token(), "/api/characters", ficha).andExpect(status().isBadRequest());

        ficha.put("habilidades", List.of(Map.of("nome", "Fúria", "descricao", "x".repeat(1000))));
        postComo(dono.token(), "/api/characters", ficha).andExpect(status().isCreated());
    }

    @Test
    void deveRecusarClasseSemNomeOuComNivelInvalido() throws Exception {
        Conta dono = registrar("JOGADOR");
        Map<String, Object> semNome = new HashMap<>(fichaDoTipo("PLAYER"));
        semNome.put("classes", List.of(Map.of("classe", " ", "nivel", 1)));
        Map<String, Object> nivelZero = new HashMap<>(fichaDoTipo("PLAYER"));
        nivelZero.put("classes", List.of(Map.of("classe", "Bardo", "nivel", 0)));

        postComo(dono.token(), "/api/characters", semNome).andExpect(status().isBadRequest());
        postComo(dono.token(), "/api/characters", nivelZero).andExpect(status().isBadRequest());
    }

    @Test
    void deveGravarArmasEArmadurasDaFicha() throws Exception {
        Conta dono = registrar("JOGADOR");
        Map<String, Object> ficha = new HashMap<>(fichaDoTipo("PLAYER"));
        ficha.put("equipamentos", List.of(
                Map.of("tipo", "ARMA", "nome", "Espada longa", "dano", "1d8", "atributo", "forca",
                        "propriedades", "Versátil"),
                Map.of("tipo", "ARMADURA", "nome", "Cota de malha", "classeArmadura", 16)));

        Long id = corpo(postComo(dono.token(), "/api/characters", ficha).andExpect(status().isCreated()))
                .get("id").asLong();

        getComo(dono.token(), "/api/characters/" + id)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.equipamentos", hasSize(2)))
                .andExpect(jsonPath("$.equipamentos[0].tipo").value("ARMA"))
                .andExpect(jsonPath("$.equipamentos[0].dano").value("1d8"))
                .andExpect(jsonPath("$.equipamentos[0].atributo").value("forca"))
                .andExpect(jsonPath("$.equipamentos[1].tipo").value("ARMADURA"))
                .andExpect(jsonPath("$.equipamentos[1].classeArmadura").value(16));

        ficha.put("equipamentos", List.of(Map.of("tipo", "ARMA", "nome", "Arco", "dano", "1d7")));
        putComo(dono.token(), "/api/characters/" + id, ficha).andExpect(status().isBadRequest());
    }

    @Test
    void deveRecusarFichaSemOsCamposObrigatorios() throws Exception {
        Conta dono = registrar("JOGADOR");
        Map<String, Object> semClasse = new HashMap<>(fichaDoTipo("PLAYER"));
        semClasse.put("classes", List.of());
        Map<String, Object> semRaca = new HashMap<>(fichaDoTipo("PLAYER"));
        semRaca.remove("raca");
        Map<String, Object> semDeslocamento = new HashMap<>(fichaDoTipo("PLAYER"));
        semDeslocamento.remove("deslocamento");

        postComo(dono.token(), "/api/characters", semClasse).andExpect(status().isBadRequest());
        postComo(dono.token(), "/api/characters", semRaca).andExpect(status().isBadRequest());
        postComo(dono.token(), "/api/characters", semDeslocamento).andExpect(status().isBadRequest());
    }

    @Test
    void deveRecusarRacaMuitoLonga() throws Exception {
        Conta dono = registrar("JOGADOR");
        Map<String, Object> ficha = new HashMap<>(fichaDoTipo("PLAYER"));
        ficha.put("raca", "x".repeat(61));

        postComo(dono.token(), "/api/characters", ficha).andExpect(status().isBadRequest());
    }

    @Test
    void deveRecusarPericiaDesconhecidaEItensForaDoLimite() throws Exception {
        Conta dono = registrar("JOGADOR");

        Map<String, Object> comPericiaInvalida = new HashMap<>(fichaDoTipo("PLAYER"));
        comPericiaInvalida.put("skills", Map.of("voar", 2));
        postComo(dono.token(), "/api/characters", comPericiaInvalida)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Perícia desconhecida: voar"));

        Map<String, Object> comBonusForaDoLimite = new HashMap<>(fichaDoTipo("PLAYER"));
        comBonusForaDoLimite.put("skills", Map.of("furtividade", 21));
        postComo(dono.token(), "/api/characters", comBonusForaDoLimite).andExpect(status().isBadRequest());

        Map<String, Object> comItemLongo = new HashMap<>(fichaDoTipo("PLAYER"));
        comItemLongo.put("items", List.of(Map.of("nome", "x".repeat(101))));
        postComo(dono.token(), "/api/characters", comItemLongo).andExpect(status().isBadRequest());

        Map<String, Object> comItensDemais = new HashMap<>(fichaDoTipo("PLAYER"));
        comItensDemais.put("items", Collections.nCopies(51, Map.of("nome", "Tocha")));
        postComo(dono.token(), "/api/characters", comItensDemais).andExpect(status().isBadRequest());
    }
}
