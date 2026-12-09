package br.com.faro.web;

import br.com.faro.geo.Lugar;
import br.com.faro.geo.ServicoEndereco;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.util.List;

/** Busca de endereços do mapa. Passa pelo servidor para usar cache e respeitar os limites dos serviços. */
@RestController
@RequestMapping("/api/geo")
public class GeoController {
    private final ServicoEndereco enderecos;

    public GeoController(ServicoEndereco enderecos) {
        this.enderecos = enderecos;
    }

    /** Sugestões enquanto a pessoa digita. */
    @GetMapping("/sugestoes")
    public ResponseEntity<List<Lugar>> sugestoes(@RequestParam String q,
                                                 @RequestParam(required = false) Double lat,
                                                 @RequestParam(required = false) Double lon) {
        validar(q);
        return comCache(enderecos.sugerir(q, valida(lat, 90), valida(lon, 180)));
    }

    /** Busca completa: rua e número, CEP, bairro, cidade ou nome de lugar. */
    @GetMapping("/buscar")
    public ResponseEntity<List<Lugar>> buscar(@RequestParam String q,
                                              @RequestParam(required = false) Double lat,
                                              @RequestParam(required = false) Double lon) {
        validar(q);
        return comCache(enderecos.buscar(q, valida(lat, 90), valida(lon, 180)));
    }

    /** Endereço aproximado de um ponto marcado no mapa (204 se não souber). */
    @GetMapping("/endereco")
    public ResponseEntity<Lugar> endereco(@RequestParam double lat, @RequestParam double lon) {
        if (Math.abs(lat) > 90 || Math.abs(lon) > 180) throw new IllegalArgumentException("Coordenadas inválidas.");
        return enderecos.endereco(lat, lon)
                .map(l -> ResponseEntity.ok().cacheControl(CacheControl.maxAge(Duration.ofHours(1))).body(l))
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    private static void validar(String q) {
        if (q.length() > 200) throw new IllegalArgumentException("Endereço longo demais.");
    }

    private static Double valida(Double v, double limite) {
        return v == null || v.isNaN() || Math.abs(v) > limite ? null : v;
    }

    private static <T> ResponseEntity<T> comCache(T corpo) {
        return ResponseEntity.ok().cacheControl(CacheControl.maxAge(Duration.ofMinutes(10))).body(corpo);
    }
}
