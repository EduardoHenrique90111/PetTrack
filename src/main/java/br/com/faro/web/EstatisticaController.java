package br.com.faro.web;

import br.com.faro.dominio.RelatoRepository;
import br.com.faro.dominio.StatusRelato;
import br.com.faro.dominio.TipoRelato;
import br.com.faro.dominio.UsuarioRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

@RestController
@RequestMapping("/api/estatisticas")
public class EstatisticaController {
    private final RelatoRepository relatos;
    private final UsuarioRepository usuarios;

    public EstatisticaController(RelatoRepository relatos, UsuarioRepository usuarios) {
        this.relatos = relatos;
        this.usuarios = usuarios;
    }

    public record Estatisticas(long reencontros, long casosAbertos, long perdidos, long encontrados,
                               long alertasUltimas24h, long usuarios) {}

    @GetMapping
    public Estatisticas resumo() {
        return new Estatisticas(
                relatos.countByStatus(StatusRelato.REENCONTRADO),
                relatos.countByStatus(StatusRelato.ATIVO),
                relatos.countByTipoAndStatus(TipoRelato.PERDIDO, StatusRelato.ATIVO),
                relatos.countByTipoAndStatus(TipoRelato.ENCONTRADO, StatusRelato.ATIVO),
                relatos.countByCriadoEmAfter(Instant.now().minus(24, ChronoUnit.HOURS)),
                usuarios.count());
    }
}
