package br.com.faro.servico;

public class NaoAutenticado extends RuntimeException {
    public NaoAutenticado(String mensagem) {
        super(mensagem);
    }
}
