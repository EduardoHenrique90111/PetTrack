package br.com.faro.web;

import br.com.faro.dominio.Notificacao;
import br.com.faro.servico.NotificacaoService;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;

/**
 * Caixa de avisos de um contato. SUPOSIÇÃO: sem login no MVP técnico; antes de ir ao ar, este
 * endpoint precisa de autenticação (código por telefone ou e-mail), como diz a especificação.
 */
@RestController
@RequestMapping("/api/notificacoes")
public class NotificacaoController {

    private final NotificacaoService servico;

    public NotificacaoController(NotificacaoService servico) {
        this.servico = servico;
    }

    public record NotificacaoDto(Long id, Long matchId, String mensagem, String canal, Instant enviadaEm) {
        static NotificacaoDto de(Notificacao n) {
            return new NotificacaoDto(n.getId(), n.getMatchId(), n.getMensagem(), n.getCanal(), n.getEnviadaEm());
        }
    }

    @GetMapping
    public List<NotificacaoDto> listar(@RequestParam String contato) {
        return servico.listar(contato.trim()).stream().map(NotificacaoDto::de).toList();
    }
}
