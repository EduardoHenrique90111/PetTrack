package br.com.faro.web;

import br.com.faro.dominio.Usuario;
import br.com.faro.match.ConfigMatch;
import br.com.faro.seguranca.Logado;
import br.com.faro.servico.ConversaService;
import br.com.faro.servico.RelatoService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/matches")
public class MatchController {
    private final RelatoService servico;
    private final ConversaService conversas;
    private final ConfigMatch cfg;

    public MatchController(RelatoService servico, ConversaService conversas, ConfigMatch cfg) {
        this.servico = servico;
        this.conversas = conversas;
        this.cfg = cfg;
    }

    @GetMapping("/{id}")
    public MatchDto buscar(@Logado(obrigatorio = false) Usuario u, @PathVariable Long id) {
        Long conversa = u == null ? null : conversas.idDoMatch(u.getId(), id).orElse(null);
        return MatchDto.de(servico.buscarMatchVisivel(id, u), cfg, u, conversa);
    }

    public record RespostaTutor(RelatoService.Resposta resposta) {}

    @PostMapping("/{id}/resposta")
    public MatchDto responder(@Logado Usuario u, @PathVariable Long id, @RequestBody RespostaTutor corpo) {
        if (corpo == null || corpo.resposta() == null) throw new IllegalArgumentException("Informe a resposta.");
        RelatoService.Respondido r = servico.responder(id, corpo.resposta(), u);
        return MatchDto.de(r.match(), cfg, u, r.conversaId());
    }
}
