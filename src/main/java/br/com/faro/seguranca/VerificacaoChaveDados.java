package br.com.faro.seguranca;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Ao subir, confere se a chave de dados atual consegue abrir os e-mails já gravados.
 * Se a chave foi trocada ou perdida, o servidor para com uma mensagem clara em vez de
 * misturar e-mails cifrados com chaves diferentes.
 */
@Component
public class VerificacaoChaveDados implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(VerificacaoChaveDados.class);

    private final JdbcTemplate jdbc;
    private final CifraEmail cifra;

    public VerificacaoChaveDados(JdbcTemplate jdbc, CifraEmail cifra) {
        this.jdbc = jdbc;
        this.cifra = cifra;
    }

    @Override
    public void run(ApplicationArguments args) {
        List<String> amostra = jdbc.queryForList(
                "SELECT email FROM usuario WHERE email LIKE 'v1:%' ORDER BY id LIMIT 1", String.class);
        if (amostra.isEmpty()) return;
        cifra.decifrar(amostra.get(0)); // lança CifraEmail.ChaveErrada se a chave não bate
        log.info("Chave de dados conferida: e-mails do banco estão cifrados e legíveis.");
    }
}
