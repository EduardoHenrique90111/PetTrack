package br.com.faro.web;

import br.com.faro.dominio.Notificacao;
import br.com.faro.dominio.Usuario;
import br.com.faro.seguranca.Logado;
import br.com.faro.servico.NotificacaoService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/notificacoes")
public class NotificacaoController {
    private final NotificacaoService servico;

    public NotificacaoController(NotificacaoService servico) {
        this.servico = servico;
    }

    public record NotificacaoDto(Long id, Long relatoId, Long matchId, Long conversaId, String mensagem, String canal,
                                 Instant enviadaEm, boolean lida) {
        static NotificacaoDto de(Notificacao n) {
            return new NotificacaoDto(n.getId(), n.getRelatoId(), n.getMatchId(), n.getConversaId(), n.getMensagem(),
                    n.getCanal(), n.getEnviadaEm(), n.isLida());
        }
    }

    public record Contagem(long naoLidas) {}

    @GetMapping
    public List<NotificacaoDto> listar(@Logado Usuario u) {
        return servico.listar(u.getId()).stream().map(NotificacaoDto::de).toList();
    }

    @GetMapping("/nao-lidas")
    public Contagem naoLidas(@Logado Usuario u) {
        return new Contagem(servico.naoLidas(u.getId()));
    }

    @PostMapping("/lidas")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void marcarLidas(@Logado Usuario u) {
        servico.marcarLidas(u.getId());
    }
}
