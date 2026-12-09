package br.com.faro.web;

import br.com.faro.dominio.MotivoDenuncia;
import br.com.faro.dominio.Usuario;
import br.com.faro.seguranca.Logado;
import br.com.faro.servico.ModeracaoService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/moderacao")
public class ModeracaoController {
    private final ModeracaoService servico;

    public ModeracaoController(ModeracaoService servico) {
        this.servico = servico;
    }

    public record ItemFilaDto(RelatoPublico relato, String responsavel, long total, Map<String, Long> motivos,
                              List<String> detalhes, Instant primeiraEm) {}

    public record OcorrenciaDto(RelatoPublico relato, String responsavel, String regiao) {}

    public record Motivo(String id, String texto) {}

    @GetMapping("/motivos")
    public List<Motivo> motivos() {
        return java.util.Arrays.stream(MotivoDenuncia.values()).map(m -> new Motivo(m.name(), m.texto())).toList();
    }

    @GetMapping("/resumo")
    public ModeracaoService.Resumo resumo(@Logado Usuario u) {
        return servico.resumo(u);
    }

    @GetMapping("/denuncias")
    public List<ItemFilaDto> fila(@Logado Usuario u) {
        return servico.fila(u).stream().map(i -> {
            Map<String, Long> motivos = new LinkedHashMap<>();
            i.motivos().forEach((m, n) -> motivos.put(m.texto(), n));
            return new ItemFilaDto(RelatoPublico.de(i.relato(), u), i.responsavel(), i.total(), motivos, i.detalhes(), i.primeiraEm());
        }).toList();
    }

    @GetMapping("/ocorrencias")
    public List<OcorrenciaDto> ocorrencias(@Logado Usuario u, @RequestParam(defaultValue = "20") int limite) {
        return servico.ocorrencias(u, limite).stream()
                .map(o -> new OcorrenciaDto(RelatoPublico.de(o.relato(), u), o.responsavel(), o.regiao())).toList();
    }

    @PostMapping("/relatos/{id}/manter")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void manter(@Logado Usuario u, @PathVariable Long id) {
        servico.manter(u, id);
    }

    @PostMapping("/relatos/{id}/remover")
    public RelatoPublico remover(@Logado Usuario u, @PathVariable Long id) {
        return RelatoPublico.de(servico.remover(u, id), u);
    }
}
