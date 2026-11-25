package br.com.faro.dominio;

public enum Especie {
    CACHORRO, GATO, OUTRO, DESCONHECIDO;

    /** Espécies compatíveis para o match. DESCONHECIDO combina com qualquer uma. */
    public boolean compativelCom(Especie outra) {
        return this == DESCONHECIDO || outra == DESCONHECIDO || this == outra;
    }
}
