package br.com.faro.dominio;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "animal")
public class Animal {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long tutorId;

    @Column(nullable = false, length = 60)
    private String nome;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Especie especie = Especie.CACHORRO;

    @Column(length = 60)
    private String raca;

    @Enumerated(EnumType.STRING)
    private Porte porte;

    @Column(length = 20)
    private String sexo;

    @Column(length = 30)
    private String idade;

    @Column(length = 80)
    private String cores;

    @Column(length = 30)
    private String microchip;

    @Column(length = 600)
    private String sinais;

    private String caminhoFoto;

    @Column(nullable = false)
    private Instant criadoEm = Instant.now();

    public Long getId() { return id; }
    public Long getTutorId() { return tutorId; }
    public void setTutorId(Long tutorId) { this.tutorId = tutorId; }
    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }
    public Especie getEspecie() { return especie; }
    public void setEspecie(Especie especie) { this.especie = especie; }
    public String getRaca() { return raca; }
    public void setRaca(String raca) { this.raca = raca; }
    public Porte getPorte() { return porte; }
    public void setPorte(Porte porte) { this.porte = porte; }
    public String getSexo() { return sexo; }
    public void setSexo(String sexo) { this.sexo = sexo; }
    public String getIdade() { return idade; }
    public void setIdade(String idade) { this.idade = idade; }
    public String getCores() { return cores; }
    public void setCores(String cores) { this.cores = cores; }
    public String getMicrochip() { return microchip; }
    public void setMicrochip(String microchip) { this.microchip = microchip; }
    public String getSinais() { return sinais; }
    public void setSinais(String sinais) { this.sinais = sinais; }
    public String getCaminhoFoto() { return caminhoFoto; }
    public void setCaminhoFoto(String caminhoFoto) { this.caminhoFoto = caminhoFoto; }
    public Instant getCriadoEm() { return criadoEm; }
}
