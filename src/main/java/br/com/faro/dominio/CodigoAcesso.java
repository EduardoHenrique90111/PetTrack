package br.com.faro.dominio;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "codigo_acesso")
public class CodigoAcesso {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long usuarioId;

    @Column(nullable = false, length = 200)
    private String hash;

    @Column(nullable = false)
    private Instant expiraEm;

    @Column(nullable = false)
    private int tentativas;

    @Column(nullable = false)
    private boolean usado;

    @Column(nullable = false)
    private Instant criadoEm = Instant.now();

    public CodigoAcesso() {}

    public CodigoAcesso(Long usuarioId, String hash, Instant expiraEm) {
        this.usuarioId = usuarioId;
        this.hash = hash;
        this.expiraEm = expiraEm;
    }

    public Long getId() { return id; }
    public Long getUsuarioId() { return usuarioId; }
    public String getHash() { return hash; }
    public Instant getExpiraEm() { return expiraEm; }
    public int getTentativas() { return tentativas; }
    public void setTentativas(int tentativas) { this.tentativas = tentativas; }
    public boolean isUsado() { return usado; }
    public void setUsado(boolean usado) { this.usado = usado; }
    public Instant getCriadoEm() { return criadoEm; }
}
