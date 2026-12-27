package com.arcana.backend.integracao;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class MagiaCatalogoIT extends IntegracaoTest {

    private static final String URL = "/api/catalogo-magias";

    @Test
    void deveTerCarregadoTodasAsMagiasETruquesDoSrd() {
        Integer total = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM catalogo_magias", Integer.class);
        Integer truques = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM catalogo_magias WHERE nivel = 0",
                Integer.class);

        assertEquals(339, total);
        assertEquals(27, truques);
    }

    @Test
    void deveTerTodasAsMagiasNaVersaoDoSrd52() throws Exception {
        Integer foraDaVersao = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM catalogo_magias WHERE versao_regras <> 'SRD 5.2'", Integer.class);

        assertEquals(0, foraDaVersao);
        getComo(registrar("JOGADOR").token(), URL + "/divine-smite")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Destruição Divina"))
                .andExpect(jsonPath("$.nomeIngles").value("Divine Smite"))
                .andExpect(jsonPath("$.tempoConjuracao").value("1 ação bônus"))
                .andExpect(jsonPath("$.classes", contains("Paladino")))
                .andExpect(jsonPath("$.versaoRegras").value("SRD 5.2"));
        getComo(registrar("JOGADOR").token(), URL + "/branding-smite")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Destruição Radiante"))
                .andExpect(jsonPath("$.nomeIngles").value("Shining Smite"));
        getComo(registrar("JOGADOR").token(), URL + "/feeblemind")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Confusão Mental"))
                .andExpect(jsonPath("$.nomeIngles").value("Befuddlement"))
                .andExpect(jsonPath("$.nivel").value(8));
        getComo(registrar("JOGADOR").token(), URL + "/power-word-heal")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Palavra de Poder Curar"))
                .andExpect(jsonPath("$.classes", contains("Bardo", "Clérigo")));
    }

    @Test
    void deveSugerirMagiasPorParteDoNomePriorizandoAClasseDaFicha() throws Exception {
        Conta jogador = registrar("JOGADOR");

        getComo(jogador.token(), URL + "?nome=fogo&classes=Clérigo")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nome").value("Tempestade de Fogo"))
                .andExpect(jsonPath("$[0].nomeIngles").value("Fire Storm"))
                .andExpect(jsonPath("$[0].classes", contains("Clérigo", "Druida", "Feiticeiro")));
        getComo(jogador.token(), URL + "?nome=fire&nivel=0")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].nome").value("Raio de Fogo"));
        getComo(jogador.token(), URL + "?nome=misseis")
                .andExpect(jsonPath("$[0].nome").value("Mísseis Mágicos"));
        getComo(jogador.token(), URL + "?nome=zzz").andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void deveDetalharMagiaComCadaCampoSeparado() throws Exception {
        Conta mestre = registrar("MESTRE");

        getComo(mestre.token(), URL + "/fireball")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Bola de Fogo"))
                .andExpect(jsonPath("$.nomeIngles").value("Fireball"))
                .andExpect(jsonPath("$.nivel").value(3))
                .andExpect(jsonPath("$.escola").value("Evocação"))
                .andExpect(jsonPath("$.tempoConjuracao").value("1 ação"))
                .andExpect(jsonPath("$.alcance").value("45 m"))
                .andExpect(jsonPath("$.componentes").value("V, S, M"))
                .andExpect(jsonPath("$.material").value("Uma bola de guano de morcego e enxofre."))
                .andExpect(jsonPath("$.duracao").value("Instantânea"))
                .andExpect(jsonPath("$.classes", contains("Feiticeiro", "Mago")))
                .andExpect(jsonPath("$.concentracao").value(false))
                .andExpect(jsonPath("$.ritual").value(false))
                .andExpect(jsonPath("$.versaoRegras").value("SRD 5.2"));
        getComo(mestre.token(), URL + "/detect-magic")
                .andExpect(jsonPath("$.concentracao").value(true))
                .andExpect(jsonPath("$.ritual").value(true));
        getComo(mestre.token(), URL + "/magia-inexistente").andExpect(status().isNotFound());
    }

    private Map<String, Object> copiaDaBolaDeFogo(String descricao) {
        Map<String, Object> magia = new HashMap<>();
        magia.put("name", campoDoCatalogo("nome"));
        magia.put("level", 3);
        magia.put("description", descricao);
        magia.put("school", campoDoCatalogo("escola"));
        magia.put("castingTime", campoDoCatalogo("tempo_conjuracao"));
        magia.put("range", campoDoCatalogo("alcance"));
        magia.put("components", "V, S, M");
        magia.put("material", campoDoCatalogo("material"));
        magia.put("duration", campoDoCatalogo("duracao"));
        magia.put("concentration", false);
        magia.put("ritual", false);
        magia.put("higherLevels", campoDoCatalogo("niveis_superiores"));
        magia.put("classes", "Feiticeiro, Mago");
        magia.put("catalogKey", "fireball");
        return magia;
    }

    private String campoDoCatalogo(String coluna) {
        return jdbcTemplate.queryForObject(
                "SELECT " + coluna + " FROM catalogo_magias WHERE chave = ?", String.class, "fireball");
    }

    private Map<String, Object> abaDeMagias(Map<String, Object> magia) {
        return Map.of("spells", List.of(magia), "spellSlots", Map.of("3", 2), "spellSlotsCurrent", Map.of("3", 2));
    }

    @Test
    void deveCopiarMagiaDoCatalogoParaAFichaEMarcarQuandoForEditada() throws Exception {
        Conta dono = registrar("JOGADOR");
        Long fichaId = criarPersonagem(dono, "PLAYER");
        String url = "/api/characters/" + fichaId + "/ficha/magias";
        String descricaoOriginal = campoDoCatalogo("descricao");

        putComo(dono.token(), url, abaDeMagias(copiaDaBolaDeFogo(descricaoOriginal)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.spells[0].catalogKey").value("fireball"))
                .andExpect(jsonPath("$.spells[0].range").value("45 m"))
                .andExpect(jsonPath("$.spells[0].editada").value(false));

        putComo(dono.token(), url, abaDeMagias(copiaDaBolaDeFogo("Minha bola de fogo.")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.spells[0].description").value("Minha bola de fogo."))
                .andExpect(jsonPath("$.spells[0].editada").value(true));
        getComo(dono.token(), URL + "/fireball").andExpect(jsonPath("$.descricao").value(descricaoOriginal));

        putComo(registrar("JOGADOR").token(), url, abaDeMagias(copiaDaBolaDeFogo("Invasão")))
                .andExpect(status().isForbidden());
    }

    @Test
    void deveGuardarAVersaoDaCopiaEMarcarComoDesatualizadaQuandoDifereDoCatalogo() throws Exception {
        Conta dono = registrar("JOGADOR");
        Long fichaId = criarPersonagem(dono, "PLAYER");
        String url = "/api/characters/" + fichaId + "/ficha/magias";
        Map<String, Object> copiaAntiga = new HashMap<>(copiaDaBolaDeFogo("Texto de uma versão anterior."));
        copiaAntiga.put("versaoRegras", "SRD 5.0");
        Map<String, Object> copiaAtual = new HashMap<>(copiaDaBolaDeFogo(campoDoCatalogo("descricao")));
        copiaAtual.put("versaoRegras", campoDoCatalogo("versao_regras"));

        putComo(dono.token(), url, abaDeMagias(copiaAntiga))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.spells[0].versaoRegras").value("SRD 5.0"))
                .andExpect(jsonPath("$.spells[0].desatualizada").value(true))
                .andExpect(jsonPath("$.spells[0].editada").value(false));
        getComo(dono.token(), url).andExpect(jsonPath("$.spells[0].versaoRegras").value("SRD 5.0"));

        putComo(dono.token(), url, abaDeMagias(copiaAtual))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.spells[0].desatualizada").value(false))
                .andExpect(jsonPath("$.spells[0].editada").value(false));
    }

    @Test
    void deveRecusarAMesmaMagiaDoCatalogoDuasVezesNaFicha() throws Exception {
        Conta dono = registrar("JOGADOR");
        Long fichaId = criarPersonagem(dono, "PLAYER");

        putComo(dono.token(), "/api/characters/" + fichaId + "/ficha/magias", Map.of(
                "spells", List.of(copiaDaBolaDeFogo(null), copiaDaBolaDeFogo("de novo")),
                "spellSlots", Map.of("3", 2)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void deveNegarAcessoSemLoginENaoPermitirAlterarOCatalogo() throws Exception {
        Conta jogador = registrar("JOGADOR");

        getComo(null, URL + "?nome=fire").andExpect(status().isUnauthorized());
        getComo(null, URL + "/fireball").andExpect(status().isUnauthorized());
        postComo(jogador.token(), URL, Map.of("nome", "Nova")).andExpect(status().isMethodNotAllowed());
        putComo(jogador.token(), URL + "/fireball", Map.of("nome", "Bola")).andExpect(status().isMethodNotAllowed());
        deleteComo(jogador.token(), URL + "/fireball").andExpect(status().isMethodNotAllowed());
    }
}
