package br.com.faro.servico;

public class EnvioIndisponivel extends RuntimeException {
    public EnvioIndisponivel(String mensagem) {
        super(mensagem);
    }
}
