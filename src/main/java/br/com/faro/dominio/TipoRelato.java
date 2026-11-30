package br.com.faro.dominio;

public enum TipoRelato {
    PERDIDO, ENCONTRADO;

    public TipoRelato oposto() {
        return this == PERDIDO ? ENCONTRADO : PERDIDO;
    }
}
