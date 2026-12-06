package br.com.faro.dominio;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "conversa")
public class Conversa {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long matchId;

    @Column(nullable = false)
    private Long tutorId;

    @Column(nullable = false)
    private Long localizadorId;

    @Column(nullable = false)
    private Instant criadaEm = Instant.now();

    @Column(nullable = false)
    private Instant atualizadaEm = Instant.now();

    public Conversa() {}

    public Conversa(Long matchId, Long tutorId, Long localizadorId) {
        this.matchId = matchId;
        this.tutorId = tutorId;
        this.localizadorId = localizadorId;
    }

    public boolean participa(Long usuarioId) {
        return tutorId.equals(usuarioId) || localizadorId.equals(usuarioId);
    }

    public Long outro(Long usuarioId) {
        return tutorId.equals(usuarioId) ? localizadorId : tutorId;
    }

    public Long getId() { return id; }
    public Long getMatchId() { return matchId; }
    public Long getTutorId() { return tutorId; }
    public Long getLocalizadorId() { return localizadorId; }
    public Instant getCriadaEm() { return criadaEm; }
    public Instant getAtualizadaEm() { return atualizadaEm; }
    public void setAtualizadaEm(Instant atualizadaEm) { this.atualizadaEm = atualizadaEm; }
}
