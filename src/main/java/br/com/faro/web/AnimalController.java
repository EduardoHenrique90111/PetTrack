package br.com.faro.web;

import br.com.faro.dominio.*;
import br.com.faro.seguranca.Logado;
import br.com.faro.servico.AnimalService;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/animais")
public class AnimalController {
    private final AnimalService servico;

    public AnimalController(AnimalService servico) {
        this.servico = servico;
    }

    public record AnimalDto(Long id, String nome, Especie especie, String raca, Porte porte, String sexo, String idade,
                            String cores, String microchip, String sinais, String fotoUrl, Instant criadoEm,
                            boolean perdido, Long alertaId) {}

    @GetMapping
    public List<AnimalDto> listar(@Logado Usuario u) {
        return servico.doTutor(u.getId()).stream().map(this::dto).toList();
    }

    @GetMapping("/{id}")
    public AnimalDto buscar(@Logado Usuario u, @PathVariable Long id) {
        return dto(servico.doTutor(u.getId(), id));
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public AnimalDto criar(@Logado Usuario u, @RequestParam(required = false) MultipartFile foto,
                           @RequestParam String nome, @RequestParam(required = false) Especie especie,
                           @RequestParam(required = false) String raca, @RequestParam(required = false) Porte porte,
                           @RequestParam(required = false) String sexo, @RequestParam(required = false) String idade,
                           @RequestParam(required = false) String cores, @RequestParam(required = false) String microchip,
                           @RequestParam(required = false) String sinais) throws IOException {
        var dados = new AnimalService.DadosAnimal(nome, especie, raca, porte, sexo, idade, cores, microchip, sinais);
        return dto(servico.criar(u.getId(), dados, bytes(foto)));
    }

    @PutMapping(path = "/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public AnimalDto atualizar(@Logado Usuario u, @PathVariable Long id, @RequestParam(required = false) MultipartFile foto,
                               @RequestParam String nome, @RequestParam(required = false) Especie especie,
                               @RequestParam(required = false) String raca, @RequestParam(required = false) Porte porte,
                               @RequestParam(required = false) String sexo, @RequestParam(required = false) String idade,
                               @RequestParam(required = false) String cores, @RequestParam(required = false) String microchip,
                               @RequestParam(required = false) String sinais) throws IOException {
        var dados = new AnimalService.DadosAnimal(nome, especie, raca, porte, sexo, idade, cores, microchip, sinais);
        return dto(servico.atualizar(u.getId(), id, dados, bytes(foto)));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remover(@Logado Usuario u, @PathVariable Long id) {
        servico.remover(u.getId(), id);
    }

    @GetMapping("/{id}/foto")
    public ResponseEntity<byte[]> foto(@Logado Usuario u, @PathVariable Long id) throws IOException {
        return ResponseEntity.ok().contentType(MediaType.IMAGE_JPEG).cacheControl(CacheControl.noCache().cachePrivate())
                .body(servico.foto(u.getId(), id));
    }

    private AnimalDto dto(Animal a) {
        Long alerta = servico.alertaAtivo(a.getId()).map(Relato::getId).orElse(null);
        String foto = a.getCaminhoFoto() == null ? null : "/api/animais/" + a.getId() + "/foto?v=" + a.getCaminhoFoto().hashCode();
        return new AnimalDto(a.getId(), a.getNome(), a.getEspecie(), a.getRaca(), a.getPorte(), a.getSexo(), a.getIdade(),
                a.getCores(), a.getMicrochip(), a.getSinais(), foto, a.getCriadoEm(), alerta != null, alerta);
    }

    private static byte[] bytes(MultipartFile f) throws IOException {
        return f == null || f.isEmpty() ? null : f.getBytes();
    }
}
