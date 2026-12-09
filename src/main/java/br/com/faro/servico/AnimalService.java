package br.com.faro.servico;

import br.com.faro.dominio.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

@Service
public class AnimalService {
    public record DadosAnimal(String nome, Especie especie, String raca, Porte porte, String sexo, String idade,
                              String cores, String microchip, String sinais) {}

    private final AnimalRepository animais;
    private final RelatoRepository relatos;
    private final ArmazenamentoFotos fotos;
    private final ConquistaService conquistas;

    public AnimalService(AnimalRepository animais, RelatoRepository relatos, ArmazenamentoFotos fotos, ConquistaService conquistas) {
        this.animais = animais;
        this.relatos = relatos;
        this.fotos = fotos;
        this.conquistas = conquistas;
    }

    @Transactional(readOnly = true)
    public List<Animal> doTutor(Long tutorId) {
        return animais.findByTutorIdOrderByCriadoEmDesc(tutorId);
    }

    @Transactional(readOnly = true)
    public Animal doTutor(Long tutorId, Long id) {
        return animais.findById(id).filter(a -> a.getTutorId().equals(tutorId))
                .orElseThrow(() -> new NoSuchElementException("Pet não encontrado."));
    }

    @Transactional
    public Animal criar(Long tutorId, DadosAnimal d, byte[] foto) throws IOException {
        Animal a = new Animal();
        a.setTutorId(tutorId);
        aplicar(a, d);
        if (foto != null && foto.length > 0) a.setCaminhoFoto(fotos.salvar(foto).nome());
        a = animais.save(a);
        conquistas.registrar(tutorId, TipoAtividade.PET, a.getId());
        return a;
    }

    @Transactional
    public Animal atualizar(Long tutorId, Long id, DadosAnimal d, byte[] foto) throws IOException {
        Animal a = doTutor(tutorId, id);
        aplicar(a, d);
        if (foto != null && foto.length > 0) {
            String antiga = a.getCaminhoFoto();
            a.setCaminhoFoto(fotos.salvar(foto).nome());
            // Os alertas guardam uma cópia própria da foto, então a antiga do pet pode sair.
            fotos.apagar(antiga);
        }
        return a;
    }

    @Transactional
    public void remover(Long tutorId, Long id) {
        Animal a = doTutor(tutorId, id);
        relatos.desvincularAnimal(a.getId());
        animais.delete(a);
        fotos.apagar(a.getCaminhoFoto());
    }

    @Transactional(readOnly = true)
    public byte[] foto(Long tutorId, Long id) throws IOException {
        Animal a = doTutor(tutorId, id);
        if (a.getCaminhoFoto() == null) throw new NoSuchElementException("Este pet ainda não tem foto.");
        return fotos.ler(a.getCaminhoFoto());
    }

    @Transactional(readOnly = true)
    public Optional<Relato> alertaAtivo(Long animalId) {
        return relatos.findFirstByAnimalIdAndTipoAndStatusOrderByCriadoEmDesc(animalId, TipoRelato.PERDIDO, StatusRelato.ATIVO);
    }

    private static void aplicar(Animal a, DadosAnimal d) {
        if (d.nome() == null || d.nome().isBlank()) throw new IllegalArgumentException("Dê um nome ao pet.");
        a.setNome(limitar(d.nome(), 60));
        a.setEspecie(d.especie() == null ? Especie.CACHORRO : d.especie());
        a.setRaca(limitar(d.raca(), 60));
        a.setPorte(d.porte());
        a.setSexo(limitar(d.sexo(), 20));
        a.setIdade(limitar(d.idade(), 30));
        a.setCores(limitar(d.cores(), 80));
        a.setMicrochip(limitar(d.microchip(), 30));
        a.setSinais(limitar(d.sinais(), 600));
    }

    static String limitar(String s, int max) {
        if (s == null || s.isBlank()) return null;
        String t = s.trim();
        return t.length() > max ? t.substring(0, max) : t;
    }
}
