package br.com.faro.dominio;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "denuncia")
public class Denuncia {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long relatoId;

    @Column(nullable = false)
    private Long autorId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private MotivoDenuncia motivo;

    @Column(length = 500)
    private String detalhe;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatusDenuncia status = StatusDenuncia.PENDENTE;

    @Column(nullable = false)
    private Instant criadaEm = Instant.now();

    private Instant resolvidaEm;

    private Long resolvidaPor;

    public Denuncia() {}

    public Denuncia(Long relatoId, Long autorId, MotivoDenuncia motivo, String detalhe) {
        this.relatoId = relatoId;
        this.autorId = autorId;
        this.motivo = motivo;
        this.detalhe = detalhe;
    }

    public void resolver(StatusDenuncia status, Long moderadorId) {
        this.status = status;
        this.resolvidaEm = Instant.now();
        this.resolvidaPor = moderadorId;
    }

    public Long getId() { return id; }
    public Long getRelatoId() { return relatoId; }
    public Long getAutorId() { return autorId; }
    public MotivoDenuncia getMotivo() { return motivo; }
    public String getDetalhe() { return detalhe; }
    public StatusDenuncia getStatus() { return status; }
    public Instant getCriadaEm() { return criadaEm; }
    public Instant getResolvidaEm() { return resolvidaEm; }
    public Long getResolvidaPor() { return resolvidaPor; }
}
