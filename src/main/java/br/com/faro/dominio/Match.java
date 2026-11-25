package br.com.faro.dominio;

import jakarta.persistence.*;

import java.time.Instant;

/** Par (pet perdido, animal encontrado) que o motor considerou parecido. Único por par. */
@Entity
@Table(name = "match_relato", uniqueConstraints =
        @UniqueConstraint(name = "uk_match_par", columnNames = {"perdido_id", "encontrado_id"}))
public class Match {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.EAGER)
    @JoinColumn(name = "perdido_id")
    private Relato perdido;

    @ManyToOne(optional = false, fetch = FetchType.EAGER)
    @JoinColumn(name = "encontrado_id")
    private Relato encontrado;

    private double score;
    private double scoreVisual;
    private double scoreCor;
    private double scoreAtributos;
    private double scoreProximidade;
    private double scoreTempo;
    private double distanciaKm;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatusMatch status = StatusMatch.SUGERIDO;

    @Column(nullable = false)
    private Instant criadoEm = Instant.now();

    private Instant respondidoEm;

    public Long getId() { return id; }
    public Relato getPerdido() { return perdido; }
    public void setPerdido(Relato perdido) { this.perdido = perdido; }
    public Relato getEncontrado() { return encontrado; }
    public void setEncontrado(Relato encontrado) { this.encontrado = encontrado; }
    public double getScore() { return score; }
    public void setScore(double score) { this.score = score; }
    public double getScoreVisual() { return scoreVisual; }
    public void setScoreVisual(double scoreVisual) { this.scoreVisual = scoreVisual; }
    public double getScoreCor() { return scoreCor; }
    public void setScoreCor(double scoreCor) { this.scoreCor = scoreCor; }
    public double getScoreAtributos() { return scoreAtributos; }
    public void setScoreAtributos(double scoreAtributos) { this.scoreAtributos = scoreAtributos; }
    public double getScoreProximidade() { return scoreProximidade; }
    public void setScoreProximidade(double scoreProximidade) { this.scoreProximidade = scoreProximidade; }
    public double getScoreTempo() { return scoreTempo; }
    public void setScoreTempo(double scoreTempo) { this.scoreTempo = scoreTempo; }
    public double getDistanciaKm() { return distanciaKm; }
    public void setDistanciaKm(double distanciaKm) { this.distanciaKm = distanciaKm; }
    public StatusMatch getStatus() { return status; }
    public void setStatus(StatusMatch status) { this.status = status; }
    public Instant getCriadoEm() { return criadoEm; }
    public Instant getRespondidoEm() { return respondidoEm; }
    public void setRespondidoEm(Instant respondidoEm) { this.respondidoEm = respondidoEm; }
}
