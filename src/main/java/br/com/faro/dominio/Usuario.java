package br.com.faro.dominio;

import br.com.faro.seguranca.CifraEmail;
import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "usuario")
public class Usuario {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Convert(converter = EmailCifrado.class)
    @Column(nullable = false, length = 512)
    private String email;

    @Column(name = "email_hash", nullable = false, length = 64)
    private String emailHash;

    @Column(length = 80)
    private String nome;

    @Column(length = 80)
    private String bairro;

    @Column(length = 30)
    private String tema;

    @Column(name = "senha_hash", length = 200)
    private String senhaHash;

    @Column(name = "senha_falhas", nullable = false)
    private int senhaFalhas;

    @Column(name = "senha_bloqueada_ate")
    private Instant senhaBloqueadaAte;

    @Column(length = 80)
    private String foto;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Papel papel = Papel.USUARIO;

    @Column(nullable = false)
    private boolean emailVerificado;

    @Column(nullable = false)
    private Instant criadoEm = Instant.now();

    private Instant ultimoAcesso;

    public Usuario() {}

    public Usuario(String email) {
        this.email = email;
    }

    @PrePersist
    @PreUpdate
    void atualizarIndice() {
        emailHash = CifraEmail.atual().indice(email);
    }

    public boolean isModerador() {
        return papel == Papel.MODERADOR;
    }

    public String nomeOuEmail() {
        return nome != null && !nome.isBlank() ? nome.trim() : email.substring(0, email.indexOf('@'));
    }

    public String nomePublico() {
        String[] partes = nomeOuEmail().split("\\s+");
        if (partes.length == 1) return partes[0];
        return partes[0] + " " + Character.toUpperCase(partes[partes.length - 1].charAt(0)) + ".";
    }

    public Long getId() { return id; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getEmailHash() { return emailHash; }
    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }
    public String getBairro() { return bairro; }
    public void setBairro(String bairro) { this.bairro = bairro; }
    public String getTema() { return tema; }
    public String getFoto() { return foto; }
    public String getSenhaHash() { return senhaHash; }
    public void setSenhaHash(String senhaHash) { this.senhaHash = senhaHash; }
    public boolean temSenha() { return senhaHash != null; }
    public int getSenhaFalhas() { return senhaFalhas; }
    public void setSenhaFalhas(int senhaFalhas) { this.senhaFalhas = senhaFalhas; }
    public Instant getSenhaBloqueadaAte() { return senhaBloqueadaAte; }
    public void setSenhaBloqueadaAte(Instant senhaBloqueadaAte) { this.senhaBloqueadaAte = senhaBloqueadaAte; }
    public void setFoto(String foto) { this.foto = foto; }
    public String fotoUrl() { return foto == null ? null : "/api/usuarios/" + id + "/foto?v=" + foto.replaceAll("[^a-z0-9]", "").substring(6, 14); }
    public void setTema(String tema) { this.tema = tema; }
    public Papel getPapel() { return papel; }
    public void setPapel(Papel papel) { this.papel = papel; }
    public boolean isEmailVerificado() { return emailVerificado; }
    public void setEmailVerificado(boolean emailVerificado) { this.emailVerificado = emailVerificado; }
    public Instant getCriadoEm() { return criadoEm; }
    public Instant getUltimoAcesso() { return ultimoAcesso; }
    public void setUltimoAcesso(Instant ultimoAcesso) { this.ultimoAcesso = ultimoAcesso; }
}
