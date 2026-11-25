package br.com.faro.servico;

import br.com.faro.imagem.Embedder;
import br.com.faro.match.ConfigMatch;
import br.com.faro.match.MotorMatch;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(ConfigMatch.class)
public class ConfiguracaoFaro {

    @Bean
    public MotorMatch motorMatch(ConfigMatch cfg, Embedder embedder) {
        return new MotorMatch(cfg, embedder.pisoVisual());
    }
}
