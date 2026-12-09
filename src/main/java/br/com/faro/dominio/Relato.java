package br.com.faro.dominio;

import br.com.faro.seguranca.CifraEmail;
import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "relato", indexes = {
        @Index(name = "idx_relato_busca", columnList = "tipo,status,latitude,longitude"),
        @Index(name = "idx_relato_contato_hash", columnList = "contato_hash")
})
public class Relato {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TipoRelato tipo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Especie especie;

    @Enumerated(EnumType.STRING)
    private Porte porte;

    @Enumerated(EnumType.STRING)
    private Situacao situacao;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatusRelato status = StatusRelato.ATIVO;

    private String nomePet;

    @Column(length = 1000)
    private String descricao;

    /** E-mail de contato, guardado cifrado. */
    @Convert(converter = EmailCifrado.class)
    @Column(nullable = false, length = 512)
    private String contato;

    @Column(name = "contato_hash", nullable = false, length = 64)
    private String contatoHash;

    @Column(nullable = false)
    private double latitude;

    @Column(nullable = false)
    private double longitude;

    @Column(nullable = false)
    private double raioKm = 10.0;

    @Column(nullable = false)
    private Instant vistoEm;

    @Column(nullable = false)
    private Instant criadoEm = Instant.now();

    private String caminhoFoto;

    private String coresPrincipais;
    private String padrao;

    @Convert(converter = VetorConverter.class)
    @Column(length = 2000)
    private double[] assinaturaCor;

    @Convert(converter = VetorConverter.class)
    @Column(length = 8000)
    private double[] embedding;

    @Column(length = 100)
    private String modeloEmbedding;

    private Long usuarioId;

    private Long animalId;

    public boolean pertenceA(Usuario u) {
        return u != null && usuarioId != null && usuarioId.equals(u.getId());
    }

    public boolean ehAvistamento() {
        return tipo == TipoRelato.ENCONTRADO && situacao == Situacao.VI_PASSANDO;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public TipoRelato getTipo() { return tipo; }
    public void setTipo(TipoRelato tipo) { this.tipo = tipo; }
    public Especie getEspecie() { return especie; }
    public void setEspecie(Especie especie) { this.especie = especie; }
    public Porte getPorte() { return porte; }
    public void setPorte(Porte porte) { this.porte = porte; }
    public Situacao getSituacao() { return situacao; }
    public void setSituacao(Situacao situacao) { this.situacao = situacao; }
    public StatusRelato getStatus() { return status; }
    public void setStatus(StatusRelato status) { this.status = status; }
    public String getNomePet() { return nomePet; }
    public void setNomePet(String nomePet) { this.nomePet = nomePet; }
    public String getDescricao() { return descricao; }
    public void setDescricao(String descricao) { this.descricao = descricao; }
    @PrePersist
    @PreUpdate
    void atualizarIndiceContato() {
        contatoHash = CifraEmail.atual().indice(contato);
    }

    public String getContato() { return contato; }
    public void setContato(String contato) { this.contato = contato; }
    public double getLatitude() { return latitude; }
    public void setLatitude(double latitude) { this.latitude = latitude; }
    public double getLongitude() { return longitude; }
    public void setLongitude(double longitude) { this.longitude = longitude; }
    public double getRaioKm() { return raioKm; }
    public void setRaioKm(double raioKm) { this.raioKm = raioKm; }
    public Instant getVistoEm() { return vistoEm; }
    public void setVistoEm(Instant vistoEm) { this.vistoEm = vistoEm; }
    public Instant getCriadoEm() { return criadoEm; }
    public void setCriadoEm(Instant criadoEm) { this.criadoEm = criadoEm; }
    public String getCaminhoFoto() { return caminhoFoto; }
    public void setCaminhoFoto(String caminhoFoto) { this.caminhoFoto = caminhoFoto; }
    public String getCoresPrincipais() { return coresPrincipais; }
    public void setCoresPrincipais(String coresPrincipais) { this.coresPrincipais = coresPrincipais; }
    public String getPadrao() { return padrao; }
    public void setPadrao(String padrao) { this.padrao = padrao; }
    public double[] getAssinaturaCor() { return assinaturaCor; }
    public void setAssinaturaCor(double[] assinaturaCor) { this.assinaturaCor = assinaturaCor; }
    public double[] getEmbedding() { return embedding; }
    public void setEmbedding(double[] embedding) { this.embedding = embedding; }

    public String getModeloEmbedding() { return modeloEmbedding; }

    public void setModeloEmbedding(String modeloEmbedding) { this.modeloEmbedding = modeloEmbedding; }
    public Long getUsuarioId() { return usuarioId; }
    public void setUsuarioId(Long usuarioId) { this.usuarioId = usuarioId; }
    public Long getAnimalId() { return animalId; }
    public void setAnimalId(Long animalId) { this.animalId = animalId; }
}
