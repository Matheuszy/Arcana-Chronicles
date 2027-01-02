package com.arcana.backend.user.model;

import com.arcana.backend.character.model.Personagem;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.Formula;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

@Entity
@Getter
@Setter
@Table(name = "usuarios")
public class Usuario implements UserDetails {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String username;

    @Column(nullable = false)
    private String email;

    @Column(nullable = false)
    @JsonIgnore
    private String password;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PapelUsuario papel = PapelUsuario.JOGADOR;

    @Enumerated(EnumType.STRING)
    @Column(name = "papel_ativo", nullable = false, length = 20)
    private PapelUsuario papelAtivo = PapelUsuario.JOGADOR;

    @Column(name = "codigo_amigo", nullable = false, unique = true, length = CodigoAmigo.TAMANHO)
    private String codigoAmigo;

    @Column(name = "ultima_nota_vista", length = 20)
    private String ultimaNotaVista;

    @Column(name = "criado_em", updatable = false)
    private LocalDateTime criadoEm;

    @Column(name = "suspensa_em")
    @JsonIgnore
    private LocalDateTime suspensaEm;

    @Column(name = "suspensa_ate")
    @JsonIgnore
    private LocalDateTime suspensaAte;

    @Column(name = "suspensao_motivo", length = 500)
    @JsonIgnore
    private String suspensaoMotivo;

    @Formula("(select f.atualizada_em from usuario_fotos f where f.usuario_id = id)")
    @JsonIgnore
    private LocalDateTime fotoAtualizadaEm;

    @OneToMany(mappedBy = "owner", cascade = CascadeType.ALL, orphanRemoval = true)
    @JsonIgnore
    private List<Personagem> personagens = new ArrayList<>();

    @PrePersist
    private void registrarCadastro() {
        if (criadoEm == null) {
            criadoEm = LocalDateTime.now();
        }
    }

    public Usuario() {}

    public boolean estaSuspensa(LocalDateTime agora) {
        return suspensaEm != null && (suspensaAte == null || suspensaAte.isAfter(agora));
    }

    public void suspender(String motivo, LocalDateTime ate, LocalDateTime agora) {
        this.suspensaEm = agora;
        this.suspensaAte = ate;
        this.suspensaoMotivo = motivo;
    }

    public void reativar() {
        this.suspensaEm = null;
        this.suspensaAte = null;
        this.suspensaoMotivo = null;
    }

    public Usuario(String username, String email, String password) {
        this.username = username;
        this.email = email;
        this.password = password;
    }

    public Usuario(String username, String email, String password, PapelUsuario papel) {
        this(username, email, password);
        this.papel = papel;
        this.papelAtivo = papel;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(
                new SimpleGrantedAuthority("ROLE_USER"),
                new SimpleGrantedAuthority("ROLE_" + papelAtivo.name()));
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return true;
    }
}
