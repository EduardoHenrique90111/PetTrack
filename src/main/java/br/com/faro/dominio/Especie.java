package br.com.faro.dominio;

public enum Especie {
    CACHORRO, GATO, OUTRO, DESCONHECIDO;

    public boolean compativelCom(Especie outra) {
        return this == DESCONHECIDO || outra == DESCONHECIDO || this == outra;
    }
}
