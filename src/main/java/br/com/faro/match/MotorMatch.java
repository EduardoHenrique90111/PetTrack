package br.com.faro.match;

import br.com.faro.dominio.TipoRelato;
import br.com.faro.imagem.CaracteristicasPelagem;
import br.com.faro.imagem.Embedder;

import java.time.Duration;
import java.util.*;

/**
 * Ranqueia candidatos: filtros duros (tipo oposto, espécie, raio, janela de tempo) e depois uma
 * nota ponderada de aparência, cor, atributos, distância e tempo. Não acessa banco nem rede.
 */
public class MotorMatch {

    private static final Set<String> PADROES_MULTICOR = Set.of("bicolor", "tricolor", "malhado");

    private final ConfigMatch cfg;
    private final double pisoVisual;

    public MotorMatch(ConfigMatch cfg, double pisoVisual) {
        this.cfg = cfg;
        this.pisoVisual = pisoVisual;
    }

    public List<ResultadoMatch> buscar(PerfilRelato consulta, Collection<PerfilRelato> candidatos) {
        List<ResultadoMatch> out = new ArrayList<>();
        for (PerfilRelato c : candidatos) {
            if (c.tipo() == consulta.tipo() || Objects.equals(c.id(), consulta.id())) continue;
            if (!consulta.especie().compativelCom(c.especie())) continue;

            PerfilRelato perdido = consulta.tipo() == TipoRelato.PERDIDO ? consulta : c;
            PerfilRelato encontrado = consulta.tipo() == TipoRelato.PERDIDO ? c : consulta;

            // Encontrado precisa ser depois do sumiço (1 dia de folga para erro de data).
            if (encontrado.vistoEm().isBefore(perdido.vistoEm().minus(Duration.ofDays(1)))) continue;
            if (encontrado.vistoEm().isAfter(perdido.vistoEm().plus(Duration.ofDays(cfg.janelaDias())))) continue;

            // O raio que vale é o do caso de perda (o tutor escolhe).
            double raio = perdido.raioKm() > 0 ? perdido.raioKm() : cfg.raioPadraoKm();
            double d = Geo.haversineKm(consulta.latitude(), consulta.longitude(), c.latitude(), c.longitude());
            if (d > raio) continue;

            double cor = CaracteristicasPelagem.similaridadeCor(consulta.assinaturaCor(), c.assinaturaCor());
            double atributos = notaAtributos(consulta, c);
            double proximidade = Geo.notaProximidade(d, raio);
            double tempo = notaTempo(perdido, encontrado);
            double outras = cfg.pesoCor() * cor + cfg.pesoAtributos() * atributos
                    + cfg.pesoProximidade() * proximidade + cfg.pesoTempo() * tempo;

            double visual, score;
            if (consulta.aparenciaComparavelCom(c)) {
                double cos = Embedder.cosseno(consulta.embedding(), c.embedding());
                visual = limitar((cos - pisoVisual) / (1 - pisoVisual));
                score = cfg.pesoVisual() * visual + outras;
            } else {
                // Vetores de modelos diferentes não dizem nada um do outro: a aparência fica de fora
                // e as outras notas são reescaladas, em vez de contar como zero.
                visual = 0;
                score = outras / (1 - cfg.pesoVisual());
            }
            if (score < cfg.limiarLista()) continue;

            out.add(new ResultadoMatch(c, arred(score), arred(d), arred(visual), arred(cor), arred(atributos),
                    arred(proximidade), arred(tempo), score >= cfg.limiarAviso()));
        }
        out.sort(Comparator.comparingDouble(ResultadoMatch::score).reversed());
        return out.size() > cfg.maxResultados() ? out.subList(0, cfg.maxResultados()) : out;
    }

    static double notaAtributos(PerfilRelato a, PerfilRelato b) {
        List<Double> partes = new ArrayList<>();
        if (a.porte() != null && b.porte() != null) {
            int gap = Math.abs(a.porte().ordinal() - b.porte().ordinal());
            partes.add(gap == 0 ? 1.0 : gap == 1 ? 0.4 : 0.0);   // porte é estimado a olho
        }
        if (a.padrao() != null && b.padrao() != null) {
            if (a.padrao().equals(b.padrao())) partes.add(1.0);
            else if (PADROES_MULTICOR.contains(a.padrao()) && PADROES_MULTICOR.contains(b.padrao())) partes.add(0.5);
            else partes.add(0.0);
        }
        if (!a.coresPrincipais().isEmpty() && !b.coresPrincipais().isEmpty()) {
            Set<String> inter = new HashSet<>(a.coresPrincipais());
            inter.retainAll(b.coresPrincipais());
            Set<String> uniao = new HashSet<>(a.coresPrincipais());
            uniao.addAll(b.coresPrincipais());
            partes.add((double) inter.size() / uniao.size());
        }
        return partes.isEmpty() ? 0.5 : partes.stream().mapToDouble(Double::doubleValue).average().orElse(0.5);
    }

    double notaTempo(PerfilRelato perdido, PerfilRelato encontrado) {
        double dias = Duration.between(perdido.vistoEm(), encontrado.vistoEm()).toMinutes() / 1440.0;
        return Math.max(0.0, 1.0 - Math.max(dias, 0) / cfg.janelaDias());
    }

    private static double limitar(double v) {
        return Math.max(0, Math.min(1, v));
    }

    private static double arred(double v) {
        return Math.round(v * 1000) / 1000.0;
    }

}
