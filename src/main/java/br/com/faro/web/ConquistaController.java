package br.com.faro.web;

import br.com.faro.dominio.TipoAtividade;
import br.com.faro.dominio.Usuario;
import br.com.faro.seguranca.Logado;
import br.com.faro.servico.ConquistaService;
import br.com.faro.servico.RelatoService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/conquistas")
public class ConquistaController {
    private final ConquistaService servico;
    private final RelatoService relatos;

    public ConquistaController(ConquistaService servico, RelatoService relatos) {
        this.servico = servico;
        this.relatos = relatos;
    }

    @GetMapping("/eu")
    public ConquistaService.Progresso eu(@Logado Usuario u) {
        return servico.progresso(u.getId());
    }

    @GetMapping("/ranking")
    public ConquistaService.Ranking ranking(@Logado Usuario u) {
        return servico.ranking(u);
    }

    public record Comparacao(Long relatoId) {}

    @PostMapping("/comparacao")
    public ConquistaService.Progresso comparacao(@Logado Usuario u, @RequestBody Comparacao corpo) {
        if (corpo == null || corpo.relatoId() == null) throw new IllegalArgumentException("Informe o relato comparado.");
        relatos.buscarVisivel(corpo.relatoId(), u);
        servico.registrar(u.getId(), TipoAtividade.COMPARACAO, corpo.relatoId());
        return servico.progresso(u.getId());
    }
}
