package br.com.faro.match;

/** Funções geográficas. Em produção com PostGIS, o filtro de raio roda no banco (ST_DWithin). */
public final class Geo {

    public static final double RAIO_TERRA_KM = 6371.0088;

    private Geo() {}

    public record Caixa(double latMin, double latMax, double lonMin, double lonMax) {}

    /** Distância em km entre dois pontos (grande círculo). */
    public static double haversineKm(double lat1, double lon1, double lat2, double lon2) {
        double p1 = Math.toRadians(lat1), p2 = Math.toRadians(lat2);
        double dp = p2 - p1, dl = Math.toRadians(lon2 - lon1);
        double a = Math.pow(Math.sin(dp / 2), 2) + Math.cos(p1) * Math.cos(p2) * Math.pow(Math.sin(dl / 2), 2);
        return 2 * RAIO_TERRA_KM * Math.asin(Math.sqrt(a));
    }

    /** Caixa que contém o círculo, para pré-filtro barato no banco antes do haversine. */
    public static Caixa caixa(double lat, double lon, double raioKm) {
        double dlat = Math.toDegrees(raioKm / RAIO_TERRA_KM);
        double dlon = Math.toDegrees(raioKm / (RAIO_TERRA_KM * Math.max(Math.cos(Math.toRadians(lat)), 1e-6)));
        return new Caixa(lat - dlat, lat + dlat, lon - dlon, lon + dlon);
    }

    /** 1,0 no mesmo ponto, cai suavemente até perto de 0 na borda do raio (1 km de 10: 0,97; 5 km: 0,47). */
    public static double notaProximidade(double distanciaKm, double raioKm) {
        if (distanciaKm >= raioKm) return 0.0;
        double x = distanciaKm / raioKm;
        return Math.exp(-3.0 * x * x);
    }

    /**
     * Ponto deslocado de forma determinística em até {@code maxMetros}, para não expor
     * o endereço exato do tutor no mapa público.
     */
    public static double[] aproximar(double lat, double lon, long semente, double maxMetros) {
        java.util.Random r = new java.util.Random(semente * 7919L + 17);
        double dist = maxMetros * (0.4 + 0.6 * r.nextDouble()) / 1000.0;
        double ang = r.nextDouble() * 2 * Math.PI;
        double dlat = Math.toDegrees(dist * Math.cos(ang) / RAIO_TERRA_KM);
        double dlon = Math.toDegrees(dist * Math.sin(ang) / (RAIO_TERRA_KM * Math.cos(Math.toRadians(lat))));
        return new double[]{lat + dlat, lon + dlon};
    }
}
