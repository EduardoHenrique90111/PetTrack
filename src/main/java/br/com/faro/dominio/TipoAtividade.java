package br.com.faro.dominio;

public enum TipoAtividade {
    RELATO(100),
    AVISTAMENTO(60),
    COMPARACAO(20),
    REENCONTRO(250),
    PET(40),
    DENUNCIA_ACEITA(30);

    private final int pontos;

    TipoAtividade(int pontos) {
        this.pontos = pontos;
    }

    public int pontos() {
        return pontos;
    }
}
