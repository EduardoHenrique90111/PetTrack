package br.com.faro.servico;

import br.com.faro.imagem.Embedder;
import br.com.faro.imagem.EmbedderCores;
import br.com.faro.imagem.EmbedderRemoto;
import org.springframework.beans.factory.annotation.Value;
import br.com.faro.match.ConfigMatch;
import br.com.faro.match.MotorMatch;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;

@Configuration
@EnableAsync
@EnableConfigurationProperties(ConfigMatch.class)
public class ConfiguracaoFaro {
    @Bean
    public Embedder embedder(@Value("${faro.visao.url:}") String url,
                             @Value("${faro.visao.piso:0.5}") double piso) {
        Embedder local = new EmbedderCores();
        return url.isBlank() ? local : new EmbedderRemoto(url, piso, local);
    }

    @Bean
    public MotorMatch motorMatch(ConfigMatch cfg, Embedder embedder) {
        return new MotorMatch(cfg, embedder.pisoVisual());
    }
}
