package com.arcana.backend.character;

import com.arcana.backend.character.model.RolagemDeAtributos;
import com.arcana.backend.character.model.TipoDeslocamento;
import com.arcana.backend.character.model.TipoEquipamento;
import com.arcana.backend.character.model.TipoJogador;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public record PersonagemRequestDto(

        @NotBlank(message = "Nome do personagem não pode ser vazio")
        @Size(max = 100, message = "Nome do personagem não pode ter mais de 100 caracteres")
        String name,

        @NotNull(message = "Tipo do personagem não pode ser nulo")
        TipoJogador kind,

        @NotNull(message = "Nível não pode ser nulo")
        @Min(value = 1, message = "Nível mínimo é 1")
        Integer level,

        @NotNull(message = "HP máximo não pode ser nulo")
        @Min(value = 1, message = "HP máximo mínimo é 1")
        Integer hpMax,

        @NotNull(message = "HP atual não pode ser nulo")
        @Min(value = 0, message = "HP atual não pode ser negativo")
        Integer hpCurrent,

        @NotNull(message = "Classe de armadura não pode ser nula")
        @Min(value = 0, message = "Classe de armadura não pode ser negativa")
        Integer armorClass,

        @NotNull(message = "Atributos não podem ser nulos")
        @Valid
        AtributosDto attributes,

        /** Chaves das perícias com proficiência (ex: "acrobacia", "arcanismo") */
        Map<String, @NotNull(message = "Bônus da perícia não pode ser nulo")
                    @Min(value = 0, message = "Bônus da perícia não pode ser negativo")
                    @Max(value = 20, message = "Bônus da perícia não pode passar de 20") Integer> skills,

        @Size(max = 30, message = "A ficha pode ter no máximo 30 armas e armaduras")
        List<@Valid EquipamentoDto> equipamentos,

        /** Magias do personagem */
        List<@Valid SpellDto> spells,

        /** Slots de magia por círculo: {"1": 4, "2": 3, ...} */
        Map<String, Integer> spellSlots,

        Map<String, Integer> spellSlotsCurrent,

        String backstory,

        String personalityPrompt,

        String avatarUrl,

        @NotEmpty(message = "A ficha precisa de ao menos uma classe")
        @Size(max = 10, message = "A ficha pode ter no máximo 10 classes")
        List<@Valid ClasseDto> classes,

        @NotNull(message = "Bônus de proficiência é obrigatório")
        @Min(value = 0, message = "Bônus de proficiência não pode ser negativo")
        @Max(value = 10, message = "Bônus de proficiência não pode passar de 10")
        Integer proficiencyBonus,

        Map<String, @NotNull(message = "Bônus do atributo não pode ser nulo")
                    @Min(value = 0, message = "Bônus do atributo não pode ser negativo")
                    @Max(value = 20, message = "Bônus do atributo não pode passar de 20") Integer> savingThrows,

        @Size(max = 50, message = "A ficha pode ter no máximo 50 itens")
        List<@Valid ItemDto> items,

        @Size(max = 30, message = "A ficha pode ter no máximo 30 habilidades de classe e subclasse")
        List<@Valid HabilidadeDto> habilidades,

        @NotBlank(message = "Raça é obrigatória")
        @Size(max = 60, message = "Raça não pode ter mais de 60 caracteres")
        String raca,

        @NotBlank(message = "Alinhamento é obrigatório")
        @Size(max = 60, message = "Alinhamento não pode ter mais de 60 caracteres")
        String alinhamento,

        @Size(max = 30, message = "A ficha pode ter no máximo 30 habilidades de raça")
        List<@Valid HabilidadeDto> habilidadesRaca,

        @Size(max = 30, message = "A ficha pode ter no máximo 30 talentos")
        List<@Valid HabilidadeDto> talentos,

        @Min(value = 0, message = "Vida temporária não pode ser negativa")
        Integer vidaTemporaria,

        @NotNull(message = "Deslocamento é obrigatório")
        @Min(value = 0, message = "Deslocamento não pode ser negativo")
        @Max(value = 300, message = "Deslocamento não pode passar de 300 metros")
        Integer deslocamento,

        Boolean inspiracao,

        @Min(value = 0, message = "Sucessos nos testes contra a morte devem ser de 0 a 3")
        @Max(value = 3, message = "Sucessos nos testes contra a morte devem ser de 0 a 3")
        Integer sucessosContraMorte,

        @Min(value = 0, message = "Falhas nos testes contra a morte devem ser de 0 a 3")
        @Max(value = 3, message = "Falhas nos testes contra a morte devem ser de 0 a 3")
        Integer falhasContraMorte,

        @Size(max = 30, message = "A ficha pode ter no máximo 30 idiomas")
        List<@NotBlank(message = "Idioma não pode ser vazio")
             @Size(max = 60, message = "Idioma não pode ter mais de 60 caracteres") String> idiomas,

        @Size(max = 30, message = "A ficha pode ter no máximo 30 proficiências em ferramentas")
        List<@NotBlank(message = "Proficiência em ferramenta não pode ser vazia")
             @Size(max = 60, message = "Proficiência em ferramenta não pode ter mais de 60 caracteres") String> proficienciasFerramentas,

        @Size(max = 30, message = "A ficha pode ter no máximo 30 proficiências em armas")
        List<@NotBlank(message = "Proficiência em arma não pode ser vazia")
             @Size(max = 60, message = "Proficiência em arma não pode ter mais de 60 caracteres") String> proficienciasArmas,

        @Size(max = 30, message = "A ficha pode ter no máximo 30 proficiências em armaduras")
        List<@NotBlank(message = "Proficiência em armadura não pode ser vazia")
             @Size(max = 60, message = "Proficiência em armadura não pode ter mais de 60 caracteres") String> proficienciasArmaduras,

        @Size(max = 60, message = "Antecedente não pode ter mais de 60 caracteres")
        String antecedente,

        @Size(max = 1000, message = "Traços de personalidade não podem ter mais de 1000 caracteres")
        String tracosPersonalidade,

        @Size(max = 1000, message = "Ideais não podem ter mais de 1000 caracteres")
        String ideais,

        @Size(max = 1000, message = "Vínculos não podem ter mais de 1000 caracteres")
        String vinculos,

        @Size(max = 1000, message = "Defeitos não podem ter mais de 1000 caracteres")
        String defeitos,

        @Size(max = 10, message = "A ficha pode ter no máximo 10 deslocamentos adicionais")
        List<@Valid DeslocamentoAdicionalDto> deslocamentosAdicionais,

        @Min(value = 0, message = "Moedas de cobre não podem ser negativas")
        @Max(value = 1000000, message = "Moedas de cobre não podem passar de 1.000.000")
        Integer moedasCobre,

        @Min(value = 0, message = "Moedas de prata não podem ser negativas")
        @Max(value = 1000000, message = "Moedas de prata não podem passar de 1.000.000")
        Integer moedasPrata,

        @Min(value = 0, message = "Moedas de electro não podem ser negativas")
        @Max(value = 1000000, message = "Moedas de electro não podem passar de 1.000.000")
        Integer moedasElectro,

        @Min(value = 0, message = "Moedas de ouro não podem ser negativas")
        @Max(value = 1000000, message = "Moedas de ouro não podem passar de 1.000.000")
        Integer moedasOuro,

        @Min(value = 0, message = "Moedas de platina não podem ser negativas")
        @Max(value = 1000000, message = "Moedas de platina não podem passar de 1.000.000")
        Integer moedasPlatina,

        @Size(max = 30, message = "Pacote de equipamento inválido")
        String pacoteEquipamento,

        @Min(value = 0, message = "A CA adicional não pode ser negativa")
        @Max(value = 20, message = "A CA adicional não pode passar de 20")
        Integer caAdicional,

        @Min(value = -10, message = "O bônus de iniciativa não pode ser menor que -10")
        @Max(value = 20, message = "O bônus de iniciativa não pode passar de 20")
        Integer bonusIniciativa,

        @Valid
        AparenciaDto aparencia,

        @Size(max = 3, message = "A ficha pode guardar no máximo 3 rolagens de atributos")
        List<@NotNull(message = "Rolagem de atributos inválida") @Valid RolagemDeAtributosDto> rolagensDeAtributos

) {
    public record RolagemDeAtributosDto(
            @NotNull(message = "Faltam os dados de Força")
            @Size(min = 4, max = 4, message = "Cada atributo rolado tem 4 dados")
            List<@NotNull @Min(value = 1, message = "Dado de atributo inválido") @Max(value = 6, message = "Dado de atributo inválido") Integer> forca,

            @NotNull(message = "Faltam os dados de Destreza")
            @Size(min = 4, max = 4, message = "Cada atributo rolado tem 4 dados")
            List<@NotNull @Min(value = 1, message = "Dado de atributo inválido") @Max(value = 6, message = "Dado de atributo inválido") Integer> destreza,

            @NotNull(message = "Faltam os dados de Constituição")
            @Size(min = 4, max = 4, message = "Cada atributo rolado tem 4 dados")
            List<@NotNull @Min(value = 1, message = "Dado de atributo inválido") @Max(value = 6, message = "Dado de atributo inválido") Integer> constituicao,

            @NotNull(message = "Faltam os dados de Inteligência")
            @Size(min = 4, max = 4, message = "Cada atributo rolado tem 4 dados")
            List<@NotNull @Min(value = 1, message = "Dado de atributo inválido") @Max(value = 6, message = "Dado de atributo inválido") Integer> inteligencia,

            @NotNull(message = "Faltam os dados de Sabedoria")
            @Size(min = 4, max = 4, message = "Cada atributo rolado tem 4 dados")
            List<@NotNull @Min(value = 1, message = "Dado de atributo inválido") @Max(value = 6, message = "Dado de atributo inválido") Integer> sabedoria,

            @NotNull(message = "Faltam os dados de Carisma")
            @Size(min = 4, max = 4, message = "Cada atributo rolado tem 4 dados")
            List<@NotNull @Min(value = 1, message = "Dado de atributo inválido") @Max(value = 6, message = "Dado de atributo inválido") Integer> carisma
    ) {
        public RolagemDeAtributos paraModelo() {
            return new RolagemDeAtributos(List.of(forca, destreza, constituicao, inteligencia, sabedoria, carisma));
        }
    }

    public record AparenciaDto(
            @Size(max = 30, message = "A idade não pode ter mais de 30 caracteres")
            String idade,

            @DecimalMin(value = "0.01", message = "A altura deve ser maior que zero")
            @Digits(integer = 2, fraction = 2, message = "A altura deve ter no máximo 2 dígitos inteiros e 2 decimais")
            BigDecimal alturaM,

            @DecimalMin(value = "0.01", message = "O peso do personagem deve ser maior que zero")
            @Digits(integer = 4, fraction = 2, message = "O peso do personagem deve ter no máximo 4 dígitos inteiros e 2 decimais")
            BigDecimal pesoKg,

            @Size(max = 40, message = "A cor dos olhos não pode ter mais de 40 caracteres")
            String olhos,

            @Size(max = 40, message = "A pele não pode ter mais de 40 caracteres")
            String pele,

            @Size(max = 40, message = "O cabelo não pode ter mais de 40 caracteres")
            String cabelo,

            @Size(max = 2000, message = "A descrição da aparência não pode ter mais de 2000 caracteres")
            String descricao
    ) {}

    public record ClasseDto(
            @NotBlank(message = "Toda classe precisa de um nome")
            @Size(max = 60, message = "Classe não pode ter mais de 60 caracteres")
            String classe,

            @Size(max = 60, message = "Subclasse não pode ter mais de 60 caracteres")
            String subclasse,

            @NotNull(message = "O nível da classe é obrigatório")
            @Min(value = 1, message = "O nível da classe deve ser de 1 a 20")
            @Max(value = 20, message = "O nível da classe deve ser de 1 a 20")
            Integer nivel,

            Integer dadoVida,

            @Min(value = 0, message = "Os dados de vida disponíveis não podem ser negativos")
            Integer dadosVidaDisponiveis
    ) {
        public ClasseDto(String classe, String subclasse, Integer nivel) {
            this(classe, subclasse, nivel, null, null);
        }
    }

    public record HabilidadeDto(
            @NotBlank(message = "Toda habilidade precisa de um nome")
            @Size(max = 100, message = "O nome da habilidade não pode ter mais de 100 caracteres")
            String nome,

            @Size(max = 1000, message = "A descrição da habilidade não pode ter mais de 1000 caracteres")
            String descricao
    ) {}

    public record EquipamentoDto(
            @NotNull(message = "Escolha se o equipamento é arma ou armadura")
            TipoEquipamento tipo,

            @NotBlank(message = "Toda arma ou armadura precisa de um nome")
            @Size(max = 100, message = "O nome da arma ou armadura não pode ter mais de 100 caracteres")
            String nome,

            @Pattern(regexp = "([1-9]|1[0-9]|20)d(4|6|8|10|12|20|100)",
                    message = "O dado de dano deve ser como 1d8 ou 2d6")
            String dano,

            String atributo,

            @Min(value = 0, message = "A CA da armadura não pode ser negativa")
            @Max(value = 30, message = "A CA da armadura não pode passar de 30")
            Integer classeArmadura,

            @Size(max = 200, message = "As propriedades não podem ter mais de 200 caracteres")
            String propriedades,

            @Size(max = 20, message = "O tipo de dano não pode ter mais de 20 caracteres")
            String tipoDano,

            @Size(max = 20, message = "A maestria não pode ter mais de 20 caracteres")
            String maestria,

            @DecimalMin(value = "0", message = "O peso não pode ser negativo")
            @Digits(integer = 4, fraction = 3, message = "O peso deve ter no máximo 4 dígitos inteiros e 3 decimais")
            BigDecimal pesoKg,

            @Size(max = 60, message = "A chave do catálogo não pode ter mais de 60 caracteres")
            String catalogKey
    ) {
        public EquipamentoDto(TipoEquipamento tipo, String nome, String dano, String atributo,
                              Integer classeArmadura, String propriedades) {
            this(tipo, nome, dano, atributo, classeArmadura, propriedades, null, null, null, null);
        }
    }

    public record ItemDto(
            @NotBlank(message = "Item não pode ser vazio")
            @Size(max = 100, message = "Item não pode ter mais de 100 caracteres")
            String nome,

            @Min(value = 1, message = "A quantidade do item deve ser de 1 a 9999")
            @Max(value = 9999, message = "A quantidade do item deve ser de 1 a 9999")
            Integer quantidade,

            @DecimalMin(value = "0", message = "O peso do item não pode ser negativo")
            @Digits(integer = 4, fraction = 4, message = "O peso do item deve ter no máximo 4 dígitos inteiros e 4 decimais")
            BigDecimal pesoKg,

            @Size(max = 60, message = "A chave do catálogo não pode ter mais de 60 caracteres")
            String catalogKey
    ) {
        public ItemDto(String nome) {
            this(nome, 1, null, null);
        }
    }

    public record DeslocamentoAdicionalDto(
            @NotNull(message = "Escolha o tipo do deslocamento adicional")
            TipoDeslocamento tipo,

            @NotNull(message = "Informe os metros do deslocamento adicional")
            @Min(value = 0, message = "O deslocamento adicional não pode ser negativo")
            @Max(value = 300, message = "O deslocamento adicional não pode passar de 300 metros")
            Integer metros,

            @Size(max = 60, message = "A origem do deslocamento não pode ter mais de 60 caracteres")
            String origem,

            Boolean temporario
    ) {}

    public record AtributosDto(
            @NotNull(message = "Força é obrigatória") @Min(value = 8, message = "Força deve ser no mínimo 8") @Max(value = 20, message = "Força deve ser no máximo 20") Integer forca,
            @NotNull(message = "Destreza é obrigatória") @Min(value = 8, message = "Destreza deve ser no mínimo 8") @Max(value = 20, message = "Destreza deve ser no máximo 20") Integer destreza,
            @NotNull(message = "Constituição é obrigatória") @Min(value = 8, message = "Constituição deve ser no mínimo 8") @Max(value = 20, message = "Constituição deve ser no máximo 20") Integer constituicao,
            @NotNull(message = "Inteligência é obrigatória") @Min(value = 8, message = "Inteligência deve ser no mínimo 8") @Max(value = 20, message = "Inteligência deve ser no máximo 20") Integer inteligencia,
            @NotNull(message = "Sabedoria é obrigatória") @Min(value = 8, message = "Sabedoria deve ser no mínimo 8") @Max(value = 20, message = "Sabedoria deve ser no máximo 20") Integer sabedoria,
            @NotNull(message = "Carisma é obrigatória") @Min(value = 8, message = "Carisma deve ser no mínimo 8") @Max(value = 20, message = "Carisma deve ser no máximo 20") Integer carisma
    ) {}

    public record SpellDto(
            @NotBlank(message = "Toda magia precisa de um nome")
            @Size(max = 100, message = "O nome da magia não pode ter mais de 100 caracteres") String name,
            @NotNull(message = "O círculo da magia é obrigatório") @Min(value = 0, message = "O círculo da magia deve ser de 0 a 9") @Max(value = 9, message = "O círculo da magia deve ser de 0 a 9") Integer level,
            String description,
            @Size(max = 30, message = "A escola da magia não pode ter mais de 30 caracteres") String school,
            @Size(max = 60, message = "O tempo de conjuração não pode ter mais de 60 caracteres") String castingTime,
            @Size(max = 60, message = "O alcance não pode ter mais de 60 caracteres") String range,
            @Size(max = 20, message = "Os componentes não podem ter mais de 20 caracteres") String components,
            @Size(max = 400, message = "O material não pode ter mais de 400 caracteres") String material,
            @Size(max = 60, message = "A duração não pode ter mais de 60 caracteres") String duration,
            Boolean concentration,
            Boolean ritual,
            @Size(max = 5000, message = "O texto de níveis superiores não pode ter mais de 5000 caracteres") String higherLevels,
            @Size(max = 200, message = "As classes da magia não podem ter mais de 200 caracteres") String classes,
            @Size(max = 60, message = "Magia do catálogo inválida") String catalogKey,
            @Size(max = 20, message = "A versão das regras da magia não pode ter mais de 20 caracteres") String versaoRegras
    ) {
        public SpellDto(String name, Integer level, String description) {
            this(name, level, description, null, null, null, null, null, null, null, null, null, null, null, null);
        }
    }
}
