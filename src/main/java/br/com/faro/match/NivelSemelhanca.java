package br.com.faro.match;

public enum NivelSemelhanca {
    MUITO_PARECIDO("muito parecido"),
    PARECIDO("parecido"),
    POSSIVEL("possivelmente parecido");

    private final String texto;

    NivelSemelhanca(String texto) {
        this.texto = texto;
    }

    public String texto() {
        return texto;
    }

    public static NivelSemelhanca de(double score, ConfigMatch cfg) {
        if (score >= cfg.limiarMuitoParecido()) return MUITO_PARECIDO;
        if (score >= cfg.limiarAviso()) return PARECIDO;
        return POSSIVEL;
    }
}
