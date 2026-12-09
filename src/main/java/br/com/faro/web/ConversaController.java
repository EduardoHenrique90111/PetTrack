package br.com.faro.web;

import br.com.faro.dominio.Usuario;
import br.com.faro.seguranca.Logado;
import br.com.faro.servico.ConversaService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/conversas")
public class ConversaController {
    private final ConversaService servico;

    public ConversaController(ConversaService servico) {
        this.servico = servico;
    }

    @GetMapping
    public List<ConversaService.Resumo> listar(@Logado Usuario u) {
        return servico.listar(u.getId());
    }

    @GetMapping("/{id}")
    public ConversaService.Detalhe abrir(@Logado Usuario u, @PathVariable Long id) {
        return servico.abrir(u.getId(), id);
    }

    public record NovaMensagem(String texto) {}

    @PostMapping("/{id}/mensagens")
    @ResponseStatus(HttpStatus.CREATED)
    public ConversaService.Item enviar(@Logado Usuario u, @PathVariable Long id, @RequestBody NovaMensagem corpo) {
        return servico.enviar(u.getId(), id, corpo == null ? null : corpo.texto());
    }
}
