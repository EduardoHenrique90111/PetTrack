package br.com.faro.dominio;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "mensagem")
public class Mensagem {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long conversaId;

    @Column(nullable = false)
    private Long autorId;

    @Column(nullable = false, length = 1000)
    private String texto;

    @Column(nullable = false)
    private Instant enviadaEm = Instant.now();

    @Column(nullable = false)
    private boolean lida;

    public Mensagem() {}

    public Mensagem(Long conversaId, Long autorId, String texto) {
        this.conversaId = conversaId;
        this.autorId = autorId;
        this.texto = texto;
    }

    public Long getId() { return id; }
    public Long getConversaId() { return conversaId; }
    public Long getAutorId() { return autorId; }
    public String getTexto() { return texto; }
    public Instant getEnviadaEm() { return enviadaEm; }
    public boolean isLida() { return lida; }
    public void setLida(boolean lida) { this.lida = lida; }
}
