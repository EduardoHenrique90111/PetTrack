package br.com.faro.dominio;

public enum MotivoDenuncia {
    DUPLICADO("Foto duplicada ou fora de contexto"),
    VENDA("Suspeita de venda de animal"),
    GOLPE("Informação falsa ou golpe"),
    OFENSIVO("Conteúdo ofensivo"),
    DADOS_PESSOAIS("Expõe dados pessoais"),
    OUTRO("Outro motivo");

    private final String texto;

    MotivoDenuncia(String texto) {
        this.texto = texto;
    }

    public String texto() {
        return texto;
    }
}
