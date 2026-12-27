package com.arcana.backend.character;

import com.arcana.backend.character.model.Atributo;
import com.arcana.backend.character.model.Carga;
import com.arcana.backend.character.model.Habilidade;
import com.arcana.backend.character.model.ItemDaFicha;
import com.arcana.backend.character.model.NivelDeCarga;
import com.arcana.backend.character.model.Pericia;
import com.arcana.backend.character.model.Personagem;
import com.arcana.backend.character.model.TipoDeslocamento;
import com.arcana.backend.character.model.TipoEquipamento;
import com.arcana.backend.character.model.TipoJogador;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public record PersonagemResponseDto(

        Long id,
        String name,
        TipoJogador kind,
        Integer level,
        Integer hpMax,
        Integer hpCurrent,
        Integer armorClass,
        AtributosDto attributes,
        Map<String, Integer> skills,
        List<EquipamentoDto> equipamentos,
        List<SpellDto> spells,
        Map<String, Integer> spellSlots,
        Map<String, Integer> spellSlotsCurrent,
        String backstory,
        String personalityPrompt,
        String avatarUrl,
        Long ownerId,
        LocalDateTime createdAt,
        List<ClasseDto> classes,
        Integer proficiencyBonus,
        Map<String, Integer> savingThrows,
        List<ItemDto> items,
        List<HabilidadeDto> habilidades,
        String raca,
        String alinhamento,
        List<HabilidadeDto> habilidadesRaca,
        List<HabilidadeDto> talentos,
        Integer vidaTemporaria,
        Integer deslocamento,
        boolean inspiracao,
        Integer sucessosContraMorte,
        Integer falhasContraMorte,
        List<String> idiomas,
        List<String> proficienciasFerramentas,
        List<String> proficienciasArmas,
        List<String> proficienciasArmaduras,
        String antecedente,
        String tracosPersonalidade,
        String ideais,
        String vinculos,
        String defeitos,
        int percepcaoPassiva,
        List<DeslocamentoAdicionalDto> deslocamentosAdicionais,
        Integer moedasCobre,
        Integer moedasPrata,
        Integer moedasElectro,
        Integer moedasOuro,
        Integer moedasPlatina,
        String pacoteEquipamento,
        List<ItemDto> itensDoPacote,
        Integer caAdicional,
        int classeArmaduraTotal,
        boolean moedasRoladas,
        Integer bonusIniciativa,
        AparenciaDto aparencia,
        CargaDto carga,
        LocalDateTime fotoAtualizadaEm

) {
    public record AparenciaDto(
            String idade,
            BigDecimal alturaM,
            BigDecimal pesoKg,
            String olhos,
            String pele,
            String cabelo,
            String descricao
    ) {}

    public record CargaDto(
            BigDecimal equipamentosKg,
            BigDecimal itensKg,
            BigDecimal moedasKg,
            BigDecimal totalKg,
            BigDecimal capacidadeKg,
            BigDecimal limiteParaEmpurrarKg,
            int semPeso,
            boolean acimaDaCapacidade,
            NivelDeCarga nivel
    ) {}

    public record ClasseDto(
            String classe,
            String subclasse,
            Integer nivel,
            Integer dadoVida,
            Integer dadosVidaDisponiveis
    ) {}

    public record HabilidadeDto(String nome, String descricao) {}

    public record EquipamentoDto(
            TipoEquipamento tipo,
            String nome,
            String dano,
            String atributo,
            Integer classeArmadura,
            String propriedades,
            String tipoDano,
            String maestria,
            BigDecimal pesoKg,
            String catalogKey,
            boolean editada
    ) {}

    public record ItemDto(
            String nome,
            int quantidade,
            BigDecimal pesoKg,
            String catalogKey,
            boolean editado
    ) {}

    public record AtributosDto(
            Integer forca,
            Integer destreza,
            Integer constituicao,
            Integer inteligencia,
            Integer sabedoria,
            Integer carisma
    ) {}

    public record DeslocamentoAdicionalDto(
            TipoDeslocamento tipo,
            Integer metros,
            String origem,
            boolean temporario
    ) {}

    public record SpellDto(
            Long id,
            String name,
            Integer level,
            String description,
            String school,
            String castingTime,
            String range,
            String components,
            String material,
            String duration,
            boolean concentration,
            boolean ritual,
            String higherLevels,
            String classes,
            String catalogKey,
            String versaoRegras,
            boolean desatualizada,
            boolean editada
    ) {}

    private static final ObjectMapper MAPPER = new ObjectMapper();

    /** Converte uma entidade Personagem para o DTO de resposta */
    public static PersonagemResponseDto from(Personagem p) {

        return new PersonagemResponseDto(
                p.getId(),
                p.getName(),
                p.getKind(),
                p.getLevel(),
                p.getHpMax(),
                p.getHpCurrent(),
                p.getArmorClass(),
                atributos(p),
                periciasEmOrdem(p),
                equipamentos(p),
                magias(p),
                espacosDeMagia(p),
                espacosDeMagiaRestantes(p),
                p.getBackstory(),
                p.getPersonalityPrompt(),
                p.getAvatarUrl(),
                p.getOwner() != null ? p.getOwner().getId() : null,
                p.getCreatedAt(),
                classes(p),
                p.getBonusProficiencia(),
                salvaguardasEmOrdem(p),
                itens(p.getItens()),
                habilidades(p.getHabilidades()),
                p.getRaca(),
                p.getAlinhamento(),
                habilidades(p.getHabilidadesRaca()),
                habilidades(p.getTalentos()),
                p.getVidaTemporaria(),
                p.getDeslocamento(),
                p.isInspiracao(),
                p.getSucessosContraMorte(),
                p.getFalhasContraMorte(),
                List.copyOf(p.getIdiomas()),
                List.copyOf(p.getProficienciasFerramentas()),
                List.copyOf(p.getProficienciasArmas()),
                List.copyOf(p.getProficienciasArmaduras()),
                p.getAntecedente(),
                p.getTracosPersonalidade(),
                p.getIdeais(),
                p.getVinculos(),
                p.getDefeitos(),
                p.calcularPercepcaoPassiva(),
                deslocamentosAdicionais(p),
                p.getMoedasCobre(),
                p.getMoedasPrata(),
                p.getMoedasElectro(),
                p.getMoedasOuro(),
                p.getMoedasPlatina(),
                p.getPacoteEquipamento(),
                itens(p.getItensDoPacote()),
                p.getCaAdicional(),
                p.getArmorClass() + p.getCaAdicional(),
                p.isMoedasRoladas(),
                p.getBonusIniciativa(),
                aparencia(p),
                carga(p),
                p.getFotoAtualizadaEm()
        );
    }

    public static AtributosDto atributos(Personagem p) {
        if (p.getAttributes() == null) return null;
        return new AtributosDto(
                p.getAttributes().getForca(),
                p.getAttributes().getDestreza(),
                p.getAttributes().getConstituicao(),
                p.getAttributes().getInteligencia(),
                p.getAttributes().getSabedoria(),
                p.getAttributes().getCarisma()
        );
    }

    public static List<SpellDto> magias(Personagem p) {
        if (p.getSpells() == null) return Collections.emptyList();
        return p.getSpells().stream()
                .map(m -> new SpellDto(m.getId(), m.getName(), m.getLevel(), m.getDescription(), m.getSchool(),
                        m.getCastingTime(), m.getRange(), m.getComponents(), m.getMaterial(), m.getDuration(),
                        m.isConcentration(), m.isRitual(), m.getHigherLevels(), m.getClasses(),
                        m.getCatalogo() == null ? null : m.getCatalogo().getChave(),
                        m.getCatalogo() == null ? null : m.getVersaoRegras(),
                        m.desatualizadaEmRelacaoAoCatalogo(), m.editadaEmRelacaoAoCatalogo()))
                .toList();
    }

    public static Map<String, Integer> espacosDeMagia(Personagem p) {
        return lerEspacos(p.getSpellSlots());
    }

    public static Map<String, Integer> espacosDeMagiaRestantes(Personagem p) {
        return p.getSpellSlotsCurrent() == null ? espacosDeMagia(p) : lerEspacos(p.getSpellSlotsCurrent());
    }

    public static List<HabilidadeDto> habilidades(List<Habilidade> habilidades) {
        return habilidades.stream()
                .map(h -> new HabilidadeDto(h.getNome(), h.getDescricao()))
                .toList();
    }

    public static List<EquipamentoDto> equipamentos(Personagem p) {
        return p.getEquipamentos().stream()
                .map(e -> new EquipamentoDto(e.getTipo(), e.getNome(), e.getDano(),
                        e.getAtributo() != null ? e.getAtributo().getChave() : null,
                        e.getClasseArmadura(), e.getPropriedades(), e.getTipoDano(), e.getMaestria(),
                        e.getPesoKg() != null ? e.getPesoKg().stripTrailingZeros() : null,
                        e.getCatalogo() != null ? e.getCatalogo().getChave() : null,
                        e.editadaEmRelacaoAoCatalogo()))
                .toList();
    }

    public static AparenciaDto aparencia(Personagem p) {
        return new AparenciaDto(p.getIdade(), semZerosAMais(p.getAlturaM()), semZerosAMais(p.getPesoKg()),
                p.getOlhos(), p.getPele(), p.getCabelo(), p.getDescricaoAparencia());
    }

    public static CargaDto carga(Personagem p) {
        Carga carga = p.calcularCarga();
        return new CargaDto(semZerosAMais(carga.equipamentosKg()), semZerosAMais(carga.itensKg()),
                semZerosAMais(carga.moedasKg()), semZerosAMais(carga.totalKg()), semZerosAMais(carga.capacidadeKg()),
                semZerosAMais(carga.limiteParaEmpurrarKg()), carga.semPeso(), carga.acimaDaCapacidade(),
                carga.nivel());
    }

    private static BigDecimal semZerosAMais(BigDecimal valor) {
        if (valor == null) return null;
        BigDecimal limpo = valor.stripTrailingZeros();
        return limpo.scale() < 0 ? limpo.setScale(0) : limpo;
    }

    public static List<ItemDto> itens(List<ItemDaFicha> itens) {
        return itens.stream()
                .map(i -> new ItemDto(i.getNome(), i.getQuantidade(),
                        i.getPesoKg() != null ? i.getPesoKg().stripTrailingZeros() : null,
                        i.getCatalogo() != null ? i.getCatalogo().getChave() : null,
                        i.editadoEmRelacaoAoCatalogo()))
                .toList();
    }

    public static List<ClasseDto> classes(Personagem p) {
        return p.getClasses().stream()
                .map(c -> new ClasseDto(c.getClasse(), c.getSubclasse(), c.getNivel(),
                        c.getDadoVida(), c.getDadosVidaDisponiveis()))
                .toList();
    }

    public static List<DeslocamentoAdicionalDto> deslocamentosAdicionais(Personagem p) {
        return p.getDeslocamentosAdicionais().stream()
                .map(d -> new DeslocamentoAdicionalDto(d.getTipo(), d.getMetros(), d.getOrigem(), d.isTemporario()))
                .toList();
    }

    private static Map<String, Integer> lerEspacos(String json) {
        if (json == null || json.isBlank()) return Collections.emptyMap();
        try {
            return MAPPER.readValue(json, new TypeReference<>() {});
        } catch (Exception ignored) {
            return Collections.emptyMap();
        }
    }

    public static Map<String, Integer> periciasEmOrdem(Personagem p) {
        Map<String, Integer> pericias = new LinkedHashMap<>();
        Arrays.stream(Pericia.values())
                .filter(pericia -> p.getSkills().containsKey(pericia.getChave()))
                .forEach(pericia -> pericias.put(pericia.getChave(), p.getSkills().get(pericia.getChave())));
        return pericias;
    }

    public static Map<String, Integer> salvaguardasEmOrdem(Personagem p) {
        Map<String, Integer> salvaguardas = new LinkedHashMap<>();
        Arrays.stream(Atributo.values())
                .filter(p.getSalvaguardas()::containsKey)
                .forEach(atributo -> salvaguardas.put(atributo.getChave(), p.getSalvaguardas().get(atributo)));
        return salvaguardas;
    }
}
