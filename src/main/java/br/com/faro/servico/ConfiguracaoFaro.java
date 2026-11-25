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

@Configuration
@EnableConfigurationProperties(ConfigMatch.class)
public class ConfiguracaoFaro {

    /**
     * Sem {@code faro.visao.url}, usa o embedder local de cores. Com a URL, usa o serviço de visão
     * computacional (OpenCLIP). Os vetores dos dois têm tamanhos diferentes e não se comparam:
     * ao ligar o serviço, recadastre ou reprocesse as fotos antigas.
     */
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
