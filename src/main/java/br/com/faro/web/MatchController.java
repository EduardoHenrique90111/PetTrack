package br.com.faro.web;

import br.com.faro.match.ConfigMatch;
import br.com.faro.servico.RelatoService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/matches")
public class MatchController {

    private final RelatoService servico;
    private final ConfigMatch cfg;

    public MatchController(RelatoService servico, ConfigMatch cfg) {
        this.servico = servico;
        this.cfg = cfg;
    }

    @GetMapping("/{id}")
    public MatchDto buscar(@PathVariable Long id) {
        return MatchDto.de(servico.buscarMatch(id), cfg);
    }

    public record RespostaTutor(RelatoService.Resposta resposta) {}

    /** O tutor responde "é o meu" (E_MEU), "talvez" (TALVEZ) ou "não é" (NAO_E). */
    @PostMapping("/{id}/resposta")
    public MatchDto responder(@PathVariable Long id, @RequestBody RespostaTutor corpo) {
        if (corpo == null || corpo.resposta() == null) throw new IllegalArgumentException("Informe a resposta.");
        return MatchDto.de(servico.responder(id, corpo.resposta()), cfg);
    }
}
