package br.com.faro.servico;

public class Conflito extends RuntimeException {
    public Conflito(String mensagem) {
        super(mensagem);
    }
}
