package com.arcana.backend.character.model;

import com.arcana.backend.user.model.Usuario;
import jakarta.persistence.*;
import org.hibernate.annotations.Formula;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Entity
@Getter
@Setter
@Table(name = "personagens")
public class Personagem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Version
    private Long version;

    @Column(nullable = false)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TipoJogador kind;

    @Column(nullable = false)
    private Integer level;

    @Column(nullable = false)
    private Integer hpMax;

    @Column(nullable = false)
    private Integer hpCurrent;

    @Column(nullable = false)
    private Integer armorClass;

    @Column(name = "vida_temporaria")
    private Integer vidaTemporaria;

    @Column(length = 30)
    private String idade;

    @Column(name = "altura_m", precision = 4, scale = 2)
    private BigDecimal alturaM;

    @Column(name = "peso_kg", precision = 6, scale = 2)
    private BigDecimal pesoKg;

    @Column(length = 40)
    private String olhos;

    @Column(length = 40)
    private String pele;

    @Column(length = 40)
    private String cabelo;

    @Column(name = "descricao_aparencia", columnDefinition = "TEXT")
    private String descricaoAparencia;

    @Formula("(select f.atualizada_em from personagem_fotos f where f.personagem_id = id)")
    private LocalDateTime fotoAtualizadaEm;

    @Column(name = "ca_adicional", nullable = false)
    private Integer caAdicional = 0;

    @Column(name = "bonus_iniciativa", nullable = false)
    private Integer bonusIniciativa = 0;

    @Column(nullable = false)
    private Integer deslocamento = 9;

    @Column(nullable = false)
    private boolean inspiracao;

    @Column(name = "sucessos_contra_morte", nullable = false)
    private Integer sucessosContraMorte = 0;

    @Column(name = "falhas_contra_morte", nullable = false)
    private Integer falhasContraMorte = 0;

    @Column(name = "moedas_cobre", nullable = false)
    private Integer moedasCobre = 0;

    @Column(name = "moedas_prata", nullable = false)
    private Integer moedasPrata = 0;

    @Column(name = "moedas_electro", nullable = false)
    private Integer moedasElectro = 0;

    @Column(name = "moedas_ouro", nullable = false)
    private Integer moedasOuro = 0;

    @Column(name = "moedas_platina", nullable = false)
    private Integer moedasPlatina = 0;

    @Column(name = "moedas_roladas", nullable = false)
    private boolean moedasRoladas;

    @ElementCollection
    @CollectionTable(name = "personagem_deslocamentos_adicionais", joinColumns = @JoinColumn(name = "personagem_id"))
    @OrderColumn(name = "posicao")
    private List<DeslocamentoAdicional> deslocamentosAdicionais = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "personagem_classes", joinColumns = @JoinColumn(name = "personagem_id"))
    @OrderColumn(name = "posicao")
    private List<ClassePersonagem> classes = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "personagem_habilidades_classe", joinColumns = @JoinColumn(name = "personagem_id"))
    @OrderColumn(name = "posicao")
    private List<Habilidade> habilidades = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "personagem_talentos", joinColumns = @JoinColumn(name = "personagem_id"))
    @OrderColumn(name = "posicao")
    private List<Habilidade> talentos = new ArrayList<>();

    @Column(length = 60)
    private String raca;

    @Column(length = 60)
    private String alinhamento;

    @ElementCollection
    @CollectionTable(name = "personagem_habilidades_raca", joinColumns = @JoinColumn(name = "personagem_id"))
    @OrderColumn(name = "posicao")
    private List<Habilidade> habilidadesRaca = new ArrayList<>();

    @Column(length = 60)
    private String antecedente;

    @Column(name = "tracos_personalidade", columnDefinition = "TEXT")
    private String tracosPersonalidade;

    @Column(columnDefinition = "TEXT")
    private String ideais;

    @Column(columnDefinition = "TEXT")
    private String vinculos;

    @Column(columnDefinition = "TEXT")
    private String defeitos;

    @Column(name = "bonus_proficiencia", nullable = false)
    private Integer bonusProficiencia = 2;

    @Embedded
    private Atributos attributes;

    @ElementCollection
    @CollectionTable(name = "personagem_salvaguardas", joinColumns = @JoinColumn(name = "personagem_id"))
    @MapKeyEnumerated(EnumType.STRING)
    @MapKeyColumn(name = "atributo")
    @Column(name = "bonus", nullable = false)
    private Map<Atributo, Integer> salvaguardas = new LinkedHashMap<>();

    @ElementCollection
    @CollectionTable(name = "personagem_itens", joinColumns = @JoinColumn(name = "personagem_id"))
    @OrderColumn(name = "posicao")
    private List<ItemDaFicha> itens = new ArrayList<>();


    @ElementCollection
    @CollectionTable(name = "personagem_idiomas", joinColumns = @JoinColumn(name = "personagem_id"))
    @OrderColumn(name = "posicao")
    @Column(name = "idioma", length = 60, nullable = false)
    private List<String> idiomas = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "personagem_proficiencias_ferramentas", joinColumns = @JoinColumn(name = "personagem_id"))
    @OrderColumn(name = "posicao")
    @Column(name = "ferramenta", length = 60, nullable = false)
    private List<String> proficienciasFerramentas = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "personagem_proficiencias_armas", joinColumns = @JoinColumn(name = "personagem_id"))
    @OrderColumn(name = "posicao")
    @Column(name = "arma", length = 60, nullable = false)
    private List<String> proficienciasArmas = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "personagem_proficiencias_armaduras", joinColumns = @JoinColumn(name = "personagem_id"))
    @OrderColumn(name = "posicao")
    @Column(name = "armadura", length = 60, nullable = false)
    private List<String> proficienciasArmaduras = new ArrayList<>();

    @Column(name = "pacote_equipamento", length = 30)
    private String pacoteEquipamento;

    @ElementCollection
    @CollectionTable(name = "personagem_itens_do_pacote", joinColumns = @JoinColumn(name = "personagem_id"))
    @OrderColumn(name = "posicao")
    private List<ItemDaFicha> itensDoPacote = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "personagem_pericias", joinColumns = @JoinColumn(name = "personagem_id"))
    @MapKeyColumn(name = "pericia")
    @Column(name = "bonus", nullable = false)
    private Map<String, Integer> skills = new LinkedHashMap<>();

    @ElementCollection
    @CollectionTable(name = "personagem_equipamentos", joinColumns = @JoinColumn(name = "personagem_id"))
    @OrderColumn(name = "posicao")
    private List<Equipamento> equipamentos = new ArrayList<>();

  
    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "personagem_id", nullable = false)
    private List<Magia> spells = new ArrayList<>();


    @Column(columnDefinition = "TEXT")
    private String spellSlots;

    @Column(columnDefinition = "TEXT")
    private String spellSlotsCurrent;

    @Column(columnDefinition = "TEXT")
    private String backstory;

    @Column(columnDefinition = "TEXT")
    private String personalityPrompt;

    @Column
    private String avatarUrl;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "owner_id", nullable = false)
    private Usuario owner;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    private void prePersist() {
        this.createdAt = LocalDateTime.now();
    }

    public Personagem() {}

    public static final int LIMITE_DE_ITENS = 50;
    public static final int LIMITE_DE_MOEDAS = 1_000_000;

    public void acrescentarMoedas(Moeda moeda, int quantidade) {
        int novoValor = moedas(moeda) + quantidade;
        if (novoValor > LIMITE_DE_MOEDAS) {
            throw new IllegalStateException("As moedas de " + moeda.getNome().toLowerCase()
                    + " passariam do limite de 1.000.000.");
        }
        definirMoedas(moeda, novoValor);
    }

    public void aplicarPacote(PacoteEquipamento pacote) {
        if (pacote.getChave().equals(pacoteEquipamento)) {
            throw new IllegalStateException("O pacote " + pacote.getNome() + " já está na ficha.");
        }
        List<ItemDaFicha> novosItens = new ArrayList<>(itens);
        itensDoPacote.forEach(doPacote -> novosItens.stream()
                .filter(item -> item.mesmoItemQue(doPacote))
                .findFirst()
                .ifPresent(novosItens::remove));
        pacote.getItens().stream().map(ItemDaFicha::copia).forEach(novosItens::add);
        if (novosItens.size() > LIMITE_DE_ITENS) {
            throw new IllegalStateException("Com o pacote " + pacote.getNome() + " a ficha passaria de "
                    + LIMITE_DE_ITENS + " itens. Remova alguns itens antes.");
        }
        itens.clear();
        itens.addAll(novosItens);
        itensDoPacote.clear();
        pacote.getItens().stream().map(ItemDaFicha::copia).forEach(itensDoPacote::add);
        pacoteEquipamento = pacote.getChave();
    }

    public int moedas(Moeda moeda) {
        return switch (moeda) {
            case COBRE -> moedasCobre;
            case PRATA -> moedasPrata;
            case ELECTRO -> moedasElectro;
            case OURO -> moedasOuro;
            case PLATINA -> moedasPlatina;
        };
    }

    public void definirMoedas(Moeda moeda, int quantidade) {
        switch (moeda) {
            case COBRE -> moedasCobre = quantidade;
            case PRATA -> moedasPrata = quantidade;
            case ELECTRO -> moedasElectro = quantidade;
            case OURO -> moedasOuro = quantidade;
            case PLATINA -> moedasPlatina = quantidade;
        }
    }

    public Carga calcularCarga() {
        BigDecimal equipamentosKg = equipamentos.stream()
                .map(Equipamento::getPesoKg)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal itensKg = itens.stream()
                .filter(item -> item.getPesoKg() != null)
                .map(item -> item.getPesoKg().multiply(BigDecimal.valueOf(item.getQuantidade())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        long totalDeMoedas = Arrays.stream(Moeda.values()).mapToLong(this::moedas).sum();
        int semPeso = (int) (equipamentos.stream().filter(e -> e.getPesoKg() == null).count()
                + itens.stream().filter(i -> i.getPesoKg() == null).count());
        int forca = attributes != null && attributes.getForca() != null ? attributes.getForca() : 10;
        return new Carga(equipamentosKg, itensKg, Carga.PESO_POR_MOEDA_KG.multiply(BigDecimal.valueOf(totalDeMoedas)),
                semPeso, forca);
    }

    public int calcularPercepcaoPassiva() {
        int sabedoria = attributes != null && attributes.getSabedoria() != null ? attributes.getSabedoria() : 10;
        int bonusDaPericia = skills.getOrDefault(Pericia.PERCEPCAO.getChave(), 0);
        return 10 + Math.floorDiv(sabedoria - 10, 2) + bonusDaPericia;
    }
}
