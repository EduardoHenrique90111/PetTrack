package br.com.faro.web;

import br.com.faro.dominio.*;
import br.com.faro.imagem.MetadadosFoto;
import br.com.faro.match.ConfigMatch;
import br.com.faro.servico.NovoRelato;
import br.com.faro.servico.RelatoService;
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
@RequestMapping("/api/relatos")
public class RelatoController {

    private final RelatoService servico;
    private final MetadadosFoto metadados;
    private final ConfigMatch cfg;

    public RelatoController(RelatoService servico, MetadadosFoto metadados, ConfigMatch cfg) {
        this.servico = servico;
        this.metadados = metadados;
        this.cfg = cfg;
    }

    public record CadastroResposta(RelatoPublico relato, List<MatchDto> matches) {}

    /**
     * Cadastra um pet perdido ou um animal encontrado (multipart/form-data) e devolve os
     * candidatos parecidos encontrados na hora.
     */
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public CadastroResposta cadastrar(@RequestParam TipoRelato tipo,
                                      @RequestParam MultipartFile foto,
                                      @RequestParam(required = false) Double latitude,
                                      @RequestParam(required = false) Double longitude,
                                      @RequestParam String contato,
                                      @RequestParam(required = false) Especie especie,
                                      @RequestParam(required = false) Porte porte,
                                      @RequestParam(required = false) Situacao situacao,
                                      @RequestParam(required = false) String nomePet,
                                      @RequestParam(required = false) String descricao,
                                      @RequestParam(required = false) Double raioKm,
                                      @RequestParam(required = false) Instant vistoEm) throws IOException {
        if (foto == null || foto.isEmpty()) throw new IllegalArgumentException("Envie uma foto.");
        byte[] bytes = foto.getBytes();
        // US03: sem coordenadas no formulário, usa o GPS gravado na foto
        MetadadosFoto.Dados exif = metadados.ler(bytes);
        if (latitude == null || longitude == null) {
            if (!exif.temLocal()) {
                throw new IllegalArgumentException("Informe a localização: a foto não tem GPS gravado.");
            }
            latitude = exif.latitude();
            longitude = exif.longitude();
        }
        if (vistoEm == null) vistoEm = exif.tiradaEm();
        validar(latitude, longitude, raioKm, contato);
        var cad = servico.cadastrar(new NovoRelato(tipo, especie, porte, situacao, nomePet, descricao,
                contato.trim(), latitude, longitude, raioKm, vistoEm, bytes));
        return new CadastroResposta(RelatoPublico.de(cad.relato()), cad.matches().stream().map(m -> MatchDto.de(m, cfg)).toList());
    }

    @GetMapping
    public List<RelatoPublico> recentes(@RequestParam(required = false) TipoRelato tipo) {
        return servico.recentes(tipo).stream().map(RelatoPublico::de).toList();
    }

    @GetMapping("/{id}")
    public RelatoPublico buscar(@PathVariable Long id) {
        return RelatoPublico.de(servico.buscar(id));
    }

    @GetMapping("/{id}/matches")
    public List<MatchDto> matches(@PathVariable Long id) {
        return servico.matchesDe(id).stream().map(m -> MatchDto.de(m, cfg)).toList();
    }

    @GetMapping("/{id}/foto")
    public ResponseEntity<byte[]> foto(@PathVariable Long id) throws IOException {
        byte[] bytes = servico.foto(id);
        MediaType tipo = bytes.length > 3 && (bytes[0] & 0xff) == 0x89 ? MediaType.IMAGE_PNG : MediaType.IMAGE_JPEG;
        return ResponseEntity.ok().contentType(tipo).cacheControl(CacheControl.noCache()).body(bytes);
    }

    public record Encerramento(boolean reencontrado) {}

    @PostMapping("/{id}/encerrar")
    public RelatoPublico encerrar(@PathVariable Long id, @RequestBody Encerramento corpo) {
        return RelatoPublico.de(servico.encerrar(id, corpo.reencontrado()));
    }

    /** Lê GPS e hora da foto para o formulário preencher o local sozinho (US03). */
    @PostMapping(path = "/metadados-foto", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public MetadadosFoto.Dados metadadosFoto(@RequestParam MultipartFile foto) throws IOException {
        return metadados.ler(foto.getBytes());
    }

    private static void validar(double lat, double lon, Double raio, String contato) {
        if (lat < -90 || lat > 90 || lon < -180 || lon > 180) throw new IllegalArgumentException("Coordenadas inválidas.");
        if (raio != null && (raio < 2 || raio > 30)) throw new IllegalArgumentException("O raio deve ficar entre 2 e 30 km.");
        if (contato == null || contato.isBlank()) throw new IllegalArgumentException("Informe um contato.");
    }
}
