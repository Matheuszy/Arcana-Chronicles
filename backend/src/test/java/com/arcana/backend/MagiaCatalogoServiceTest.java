package com.arcana.backend;

import com.arcana.backend.character.MagiaCatalogoResumoDto;
import com.arcana.backend.character.model.MagiaCatalogo;
import com.arcana.backend.character.repository.MagiaCatalogoRepository;
import com.arcana.backend.character.service.MagiaCatalogoService;
import com.arcana.backend.config.exception.RecursoNaoEncontradoException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MagiaCatalogoServiceTest {

    private static final MagiaCatalogo BOLA_DE_FOGO = magia("fireball", "Bola de Fogo", "Fireball", 3,
            List.of("Feiticeiro", "Mago"));
    private static final MagiaCatalogo RAIO_DE_FOGO = magia("fire-bolt", "Raio de Fogo", "Fire Bolt", 0,
            List.of("Feiticeiro", "Mago"));
    private static final MagiaCatalogo TEMPESTADE_DE_FOGO = magia("fire-storm", "Tempestade de Fogo", "Fire Storm", 7,
            List.of("Clérigo", "Druida"));
    private static final MagiaCatalogo BOLA_DE_FOGO_RETARDADA = magia("delayed-blast-fireball",
            "Bola de Fogo Retardada", "Delayed Blast Fireball", 7, List.of("Feiticeiro", "Mago"));

    @Mock
    private MagiaCatalogoRepository repository;

    private MagiaCatalogoService service;

    @BeforeEach
    void setUp() {
        service = new MagiaCatalogoService(repository);
    }

    private static String busca(String nome) {
        return Normalizer.normalize(nome, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT);
    }

    private static MagiaCatalogo magia(String chave, String nome, String nomeIngles, int nivel, List<String> classes) {
        return new MagiaCatalogo(chave, nome, busca(nome), "SRD 5.1", nivel, "Evocação", "1 ação",
                "45 m", "V, S, M", "Uma pequena bola de guano de morcego e enxofre.", "Instantânea", false, false,
                "Um rastro brilhante dispara.", null, new ArrayList<>(classes), nomeIngles, busca(nomeIngles));
    }

    private List<String> nomes(List<MagiaCatalogoResumoDto> sugestoes) {
        return sugestoes.stream().map(MagiaCatalogoResumoDto::nome).toList();
    }

    @Test
    void deveSugerirPeloNomeEmPortuguesComQuemComecaPeloTermoPrimeiro() {
        when(repository.buscarPorNome("bola"))
                .thenReturn(List.of(BOLA_DE_FOGO_RETARDADA, TEMPESTADE_DE_FOGO, BOLA_DE_FOGO));

        var sugestoes = service.sugerir("  BOLA ", null, null, null);

        assertEquals(List.of("Bola de Fogo", "Bola de Fogo Retardada", "Tempestade de Fogo"), nomes(sugestoes));
        assertEquals(List.of("Feiticeiro", "Mago"), sugestoes.get(0).classes());
        assertEquals("Fireball", sugestoes.get(0).nomeIngles());
    }

    @Test
    void deveColocarPrimeiroQuemComecaPeloTermoNoNomeEmIngles() {
        when(repository.buscarPorNome("fire"))
                .thenReturn(List.of(BOLA_DE_FOGO_RETARDADA, TEMPESTADE_DE_FOGO, BOLA_DE_FOGO, RAIO_DE_FOGO));

        var sugestoes = service.sugerir("fire", null, null, null);

        assertEquals(List.of("Bola de Fogo", "Raio de Fogo", "Tempestade de Fogo", "Bola de Fogo Retardada"),
                nomes(sugestoes));
    }

    @Test
    void deveIgnorarAcentosEEspacosRepetidosNoTermo() {
        when(repository.buscarPorNome("raio de fogo")).thenReturn(List.of(RAIO_DE_FOGO));

        assertEquals(List.of("Raio de Fogo"), nomes(service.sugerir("Ráio   de Fôgo", null, null, null)));
    }

    @Test
    void devePriorizarAsClassesDaFichaEscritasEmPortuguesSemBloquearAsDemais() {
        when(repository.buscarPorNome("fogo"))
                .thenReturn(List.of(BOLA_DE_FOGO_RETARDADA, TEMPESTADE_DE_FOGO, BOLA_DE_FOGO, RAIO_DE_FOGO));

        var sugestoes = service.sugerir("fogo", null, null, List.of(" CLÉRIGO ", "Classe inventada"));

        assertEquals(List.of("Tempestade de Fogo", "Bola de Fogo", "Bola de Fogo Retardada", "Raio de Fogo"),
                nomes(sugestoes));
    }

    @Test
    void deveAceitarAsClassesDaFichaEscritasEmIngles() {
        when(repository.buscarPorNome("fogo")).thenReturn(List.of(BOLA_DE_FOGO, TEMPESTADE_DE_FOGO));

        assertEquals(List.of("Tempestade de Fogo", "Bola de Fogo"),
                nomes(service.sugerir("fogo", null, null, List.of("druid"))));
    }

    @Test
    void deveFiltrarPorNivelQuandoInformado() {
        when(repository.buscarPorNomeENivel("fogo", 0)).thenReturn(List.of(RAIO_DE_FOGO));

        assertEquals(List.of("Raio de Fogo"), nomes(service.sugerir("fogo", 0, null, null)));
        verify(repository, never()).buscarPorNome(anyString());
    }

    @Test
    void deveSepararTruquesDasMagiasDeCirculoQuandoPedido() {
        when(repository.buscarPorNomeENivel("fogo", 0)).thenReturn(List.of(RAIO_DE_FOGO));
        when(repository.buscarPorNomeAcimaDoNivel("fogo", 0))
                .thenReturn(List.of(BOLA_DE_FOGO, TEMPESTADE_DE_FOGO));

        assertEquals(List.of("Raio de Fogo"), nomes(service.sugerir("fogo", null, true, null)));
        assertEquals(List.of("Bola de Fogo", "Tempestade de Fogo"), nomes(service.sugerir("fogo", null, false, null)));
        assertTrue(service.sugerir("fogo", 3, true, null).isEmpty());
        assertTrue(service.sugerir("fogo", 0, false, null).isEmpty());
    }

    @Test
    void deveLimitarAQuantidadeDeSugestoes() {
        List<MagiaCatalogo> muitas = IntStream.range(0, 30)
                .mapToObj(i -> magia("magia-" + i, "Magia " + (100 + i), "Spell " + (100 + i), 1, List.of("Mago")))
                .toList();
        when(repository.buscarPorNome("magia")).thenReturn(muitas);

        var sugestoes = service.sugerir("magia", null, null, null);

        assertEquals(MagiaCatalogoService.LIMITE_DE_SUGESTOES, sugestoes.size());
        assertEquals("Magia 100", sugestoes.get(0).nome());
    }

    @Test
    void deveDevolverListaVaziaSemConsultarOBancoParaTermoVazioLongoOuNivelInvalido() {
        assertTrue(service.sugerir("   ", null, null, null).isEmpty());
        assertTrue(service.sugerir(null, null, null, null).isEmpty());
        assertTrue(service.sugerir("a".repeat(MagiaCatalogoService.TAMANHO_MAXIMO_DO_TERMO + 1), null, null, null).isEmpty());
        assertTrue(service.sugerir("fogo", 10, null, null).isEmpty());
        assertTrue(service.sugerir("fogo", -1, null, null).isEmpty());
        verifyNoInteractions(repository);
    }

    @Test
    void deveDevolverListaVaziaQuandoNenhumaMagiaCombina() {
        when(repository.buscarPorNome("xyz")).thenReturn(List.of());

        assertTrue(service.sugerir("xyz", null, null, List.of("Mago")).isEmpty());
    }

    @Test
    void deveDetalharMagiaPelaChaveComTodosOsCampos() {
        when(repository.findById("fireball")).thenReturn(Optional.of(BOLA_DE_FOGO));

        var detalhe = service.detalhar(" FireBall ");

        assertEquals("Bola de Fogo", detalhe.nome());
        assertEquals("Fireball", detalhe.nomeIngles());
        assertEquals(3, detalhe.nivel());
        assertEquals("45 m", detalhe.alcance());
        assertEquals("V, S, M", detalhe.componentes());
        assertEquals("Uma pequena bola de guano de morcego e enxofre.", detalhe.material());
        assertEquals("SRD 5.1", detalhe.versaoRegras());
    }

    @Test
    void deveResponderNaoEncontradoParaChaveInexistente() {
        when(repository.findById("wish-2")).thenReturn(Optional.empty());

        assertThrows(RecursoNaoEncontradoException.class, () -> service.detalhar("wish-2"));
    }
}
