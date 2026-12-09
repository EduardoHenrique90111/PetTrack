package br.com.faro.web;

import br.com.faro.dominio.*;
import br.com.faro.imagem.MetadadosFoto;
import br.com.faro.match.ConfigMatch;
import br.com.faro.seguranca.Logado;
import br.com.faro.servico.*;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/relatos")
public class RelatoController {
    private final RelatoService servico;
    private final AnimalService animais;
    private final ModeracaoService moderacao;
    private final MetadadosFoto metadados;
    private final ConfigMatch cfg;

    public RelatoController(RelatoService servico, AnimalService animais, ModeracaoService moderacao,
                            MetadadosFoto metadados, ConfigMatch cfg) {
        this.servico = servico;
        this.animais = animais;
        this.moderacao = moderacao;
        this.metadados = metadados;
        this.cfg = cfg;
    }

    public record CadastroResposta(RelatoPublico relato, List<MatchDto> matches) {}

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public CadastroResposta cadastrar(@Logado Usuario u,
                                      @RequestParam TipoRelato tipo,
                                      @RequestParam(required = false) MultipartFile foto,
                                      @RequestParam(required = false) Long animalId,
                                      @RequestParam(required = false) Double latitude,
                                      @RequestParam(required = false) Double longitude,
                                      @RequestParam(required = false) Especie especie,
                                      @RequestParam(required = false) Porte porte,
                                      @RequestParam(required = false) Situacao situacao,
                                      @RequestParam(required = false) String nomePet,
                                      @RequestParam(required = false) String descricao,
                                      @RequestParam(required = false) Double raioKm,
                                      @RequestParam(required = false) Instant vistoEm) throws IOException {
        Animal animal = animalId == null ? null : animais.doTutor(u.getId(), animalId);
        byte[] bytes;
        if (foto != null && !foto.isEmpty()) {
            bytes = foto.getBytes();
        } else if (animal != null && animal.getCaminhoFoto() != null) {
            bytes = animais.foto(u.getId(), animal.getId());
        } else {
            throw new IllegalArgumentException("Envie uma foto.");
        }
        MetadadosFoto.Dados exif = metadados.ler(bytes);
        if (latitude == null || longitude == null) {
            if (!exif.temLocal()) {
                throw new IllegalArgumentException("Informe a localização: a foto não tem GPS gravado.");
            }
            latitude = exif.latitude();
            longitude = exif.longitude();
        }
        if (vistoEm == null && exif.tiradaEm() != null
                && exif.tiradaEm().isAfter(Instant.now().minus(Duration.ofDays(cfg.janelaDias())))) {
            // Uma foto antiga da galeria não deve jogar o relato para meses atrás (ele sairia da busca).
            vistoEm = exif.tiradaEm();
        }
        if (vistoEm != null && vistoEm.isAfter(Instant.now().plusSeconds(300))) {
            throw new IllegalArgumentException("A data não pode estar no futuro.");
        }
        if (vistoEm != null && vistoEm.isBefore(Instant.now().minus(Duration.ofDays(365)))) {
            throw new IllegalArgumentException("A data está muito no passado. Confira o dia em que o animal foi visto.");
        }
        validar(latitude, longitude, raioKm);
        if (animal != null && tipo == TipoRelato.PERDIDO) {
            if (nomePet == null || nomePet.isBlank()) nomePet = animal.getNome();
            if (especie == null) especie = animal.getEspecie();
            if (porte == null) porte = animal.getPorte();
        }
        if (descricao != null && descricao.length() > 1000) descricao = descricao.substring(0, 1000);
        if (nomePet != null && nomePet.length() > 60) nomePet = nomePet.substring(0, 60);
        var cad = servico.cadastrar(new NovoRelato(tipo, especie, porte, situacao, nomePet, descricao,
                u.getEmail(), latitude, longitude, raioKm, vistoEm, bytes, u.getId(), animal == null ? null : animal.getId()));
        return new CadastroResposta(RelatoPublico.de(cad.relato(), u),
                cad.matches().stream().map(m -> MatchDto.de(m, cfg, u, null)).toList());
    }

    @GetMapping
    public List<RelatoPublico> recentes(@Logado(obrigatorio = false) Usuario u,
                                        @RequestParam(required = false) TipoRelato tipo,
                                        @RequestParam(required = false) Double latMin,
                                        @RequestParam(required = false) Double latMax,
                                        @RequestParam(required = false) Double lonMin,
                                        @RequestParam(required = false) Double lonMax,
                                        @RequestParam(defaultValue = "200") int limite) {
        List<Relato> lista = latMin != null && latMax != null && lonMin != null && lonMax != null
                ? servico.naArea(latMin, latMax, lonMin, lonMax, limite).stream()
                    .filter(r -> tipo == null || r.getTipo() == tipo).toList()
                : servico.recentes(tipo);
        return lista.stream().map(r -> RelatoPublico.de(r, u)).toList();
    }

    @GetMapping("/meus")
    public List<RelatoPublico> meus(@Logado Usuario u) {
        return servico.doUsuario(u.getId()).stream().map(r -> RelatoPublico.de(r, u)).toList();
    }

    @GetMapping("/{id}")
    public RelatoPublico buscar(@Logado(obrigatorio = false) Usuario u, @PathVariable Long id) {
        return RelatoPublico.de(servico.buscarVisivel(id, u), u);
    }

    @GetMapping("/{id}/matches")
    public List<MatchDto> matches(@Logado(obrigatorio = false) Usuario u, @PathVariable Long id) {
        servico.buscarVisivel(id, u);
        return servico.matchesDe(id).stream().map(m -> MatchDto.de(m, cfg, u, null)).toList();
    }

    @GetMapping("/{id}/foto")
    public ResponseEntity<byte[]> foto(@PathVariable Long id) throws IOException {
        byte[] bytes = servico.foto(id);
        MediaType tipo = bytes.length > 3 && (bytes[0] & 0xff) == 0x89 ? MediaType.IMAGE_PNG : MediaType.IMAGE_JPEG;
        return ResponseEntity.ok().contentType(tipo).cacheControl(CacheControl.noCache()).body(bytes);
    }

    public record Encerramento(boolean reencontrado) {}

    @PostMapping("/{id}/encerrar")
    public RelatoPublico encerrar(@Logado Usuario u, @PathVariable Long id, @RequestBody Encerramento corpo) {
        return RelatoPublico.de(servico.encerrar(id, corpo != null && corpo.reencontrado(), u), u);
    }

    public record NovaDenuncia(MotivoDenuncia motivo, String detalhe) {}

    @PostMapping("/{id}/denunciar")
    @ResponseStatus(HttpStatus.CREATED)
    public void denunciar(@Logado Usuario u, @PathVariable Long id, @RequestBody NovaDenuncia corpo) {
        if (corpo == null) throw new IllegalArgumentException("Escolha o motivo da denúncia.");
        moderacao.denunciar(u, id, corpo.motivo(), corpo.detalhe());
    }

    @PostMapping(path = "/metadados-foto", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public MetadadosFoto.Dados metadadosFoto(@RequestParam MultipartFile foto) throws IOException {
        return metadados.ler(foto.getBytes());
    }

    private static void validar(double lat, double lon, Double raio) {
        if (lat < -90 || lat > 90 || lon < -180 || lon > 180) throw new IllegalArgumentException("Coordenadas inválidas.");
        if (raio != null && (raio < 2 || raio > 30)) throw new IllegalArgumentException("O raio deve ficar entre 2 e 30 km.");
    }
}
