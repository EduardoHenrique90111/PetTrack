package br.com.faro.dominio;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "atividade")
public class Atividade {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long usuarioId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private TipoAtividade tipo;

    @Column(nullable = false)
    private int pontos;

    private Long referenciaId;

    @Column(nullable = false)
    private Instant criadaEm = Instant.now();

    public Atividade() {}

    public Atividade(Long usuarioId, TipoAtividade tipo, Long referenciaId) {
        this.usuarioId = usuarioId;
        this.tipo = tipo;
        this.pontos = tipo.pontos();
        this.referenciaId = referenciaId;
    }

    public Long getId() { return id; }
    public Long getUsuarioId() { return usuarioId; }
    public TipoAtividade getTipo() { return tipo; }
    public int getPontos() { return pontos; }
    public Long getReferenciaId() { return referenciaId; }
    public Instant getCriadaEm() { return criadaEm; }
}
