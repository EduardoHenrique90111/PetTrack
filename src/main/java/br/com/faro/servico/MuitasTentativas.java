package br.com.faro.servico;

public class MuitasTentativas extends RuntimeException {
    public MuitasTentativas(String mensagem) {
        super(mensagem);
    }
}
