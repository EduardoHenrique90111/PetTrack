package br.com.faro.dominio;

import jakarta.persistence.*;

import java.time.Instant;

/** Um relato é um pet perdido (cadastrado pelo tutor) ou um animal encontrado/avistado. */
@Entity
@Table(name = "relato", indexes = {
        @Index(name = "idx_relato_busca", columnList = "tipo,status,latitude,longitude")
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

    /** Nome do pet (só para PERDIDO). */
    private String nomePet;

    @Column(length = 1000)
    private String descricao;

    /** Contato de quem criou o relato. Nunca é exposto na API pública. */
    @Column(nullable = false)
    private String contato;

    @Column(nullable = false)
    private double latitude;

    @Column(nullable = false)
    private double longitude;

    @Column(nullable = false)
    private double raioKm = 10.0;

    /** Quando o animal foi visto pela última vez (PERDIDO) ou avistado (ENCONTRADO). */
    @Column(nullable = false)
    private Instant vistoEm;

    @Column(nullable = false)
    private Instant criadoEm = Instant.now();

    private String caminhoFoto;

    // Características extraídas da foto
    private String coresPrincipais;   // ex.: "caramelo,branco"
    private String padrao;            // sólido, bicolor, tricolor, malhado

    @Convert(converter = VetorConverter.class)
    @Column(length = 2000)
    private double[] assinaturaCor;

    @Convert(converter = VetorConverter.class)
    @Column(length = 8000)
    private double[] embedding;

    /** Modelo que gerou o {@link #embedding} (ex.: "cores-v1"). Só vetores do mesmo modelo se comparam. */
    @Column(length = 100)
    private String modeloEmbedding;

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
}
