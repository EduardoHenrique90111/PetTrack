package br.com.faro.dominio;

/** PERDIDO: o tutor perdeu o pet. ENCONTRADO: alguém encontrou ou avistou um animal. */
public enum TipoRelato {
    PERDIDO, ENCONTRADO;

    public TipoRelato oposto() {
        return this == PERDIDO ? ENCONTRADO : PERDIDO;
    }
}
