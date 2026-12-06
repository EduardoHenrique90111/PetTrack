package br.com.faro.dominio;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "notificacao", indexes = @Index(name = "idx_notif_contato", columnList = "contato"))
public class Notificacao {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String contato;

    private Long relatoId;

    private Long matchId;

    @Column(nullable = false, length = 500)
    private String mensagem;

    @Column(nullable = false)
    private String canal;

    @Column(nullable = false)
    private Instant enviadaEm = Instant.now();

    private boolean lida;

    private Long usuarioId;

    private Long conversaId;

    public Notificacao() {}

    public Notificacao(String contato, Long relatoId, Long matchId, String mensagem, String canal) {
        this.contato = contato;
        this.relatoId = relatoId;
        this.matchId = matchId;
        this.mensagem = mensagem;
        this.canal = canal;
    }

    public Long getId() { return id; }
    public String getContato() { return contato; }
    public Long getRelatoId() { return relatoId; }
    public Long getMatchId() { return matchId; }
    public String getMensagem() { return mensagem; }
    public String getCanal() { return canal; }
    public Instant getEnviadaEm() { return enviadaEm; }
    public boolean isLida() { return lida; }
    public void setLida(boolean lida) { this.lida = lida; }
    public Long getUsuarioId() { return usuarioId; }
    public void setUsuarioId(Long usuarioId) { this.usuarioId = usuarioId; }
    public Long getConversaId() { return conversaId; }
    public void setConversaId(Long conversaId) { this.conversaId = conversaId; }
}
