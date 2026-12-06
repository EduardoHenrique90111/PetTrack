package br.com.faro.servico;

public class SemPermissao extends RuntimeException {
    public SemPermissao(String mensagem) {
        super(mensagem);
    }
}
