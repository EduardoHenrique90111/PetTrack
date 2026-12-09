package br.com.faro.geo;

public class GeoIndisponivel extends RuntimeException {
    public GeoIndisponivel(String mensagem) {
        super(mensagem);
    }
}
