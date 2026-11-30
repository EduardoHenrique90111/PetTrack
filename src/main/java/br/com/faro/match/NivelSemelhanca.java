package br.com.faro.match;

/**
 * Como a semelhança é mostrada às pessoas. A nota numérica ainda não foi calibrada com pares
 * reais, então nenhuma tela ou aviso mostra porcentagem: só estes níveis. Um nível alto não
 * confirma que é o mesmo animal; só o tutor confirma.
 */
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
