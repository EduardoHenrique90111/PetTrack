package br.com.faro.match;

public final class Geo {
    public static final double RAIO_TERRA_KM = 6371.0088;

    private Geo() {}

    public record Caixa(double latMin, double latMax, double lonMin, double lonMax) {}

    public static double haversineKm(double lat1, double lon1, double lat2, double lon2) {
        double p1 = Math.toRadians(lat1), p2 = Math.toRadians(lat2);
        double dp = p2 - p1, dl = Math.toRadians(lon2 - lon1);
        double a = Math.pow(Math.sin(dp / 2), 2) + Math.cos(p1) * Math.cos(p2) * Math.pow(Math.sin(dl / 2), 2);
        return 2 * RAIO_TERRA_KM * Math.asin(Math.sqrt(a));
    }

    public static Caixa caixa(double lat, double lon, double raioKm) {
        double dlat = Math.toDegrees(raioKm / RAIO_TERRA_KM);
        double dlon = Math.toDegrees(raioKm / (RAIO_TERRA_KM * Math.max(Math.cos(Math.toRadians(lat)), 1e-6)));
        return new Caixa(lat - dlat, lat + dlat, lon - dlon, lon + dlon);
    }

    public static double notaProximidade(double distanciaKm, double raioKm) {
        if (distanciaKm >= raioKm) return 0.0;
        double x = distanciaKm / raioKm;
        return Math.exp(-3.0 * x * x);
    }

    public static final double CELULA_PRIVADA_METROS = 500;

    public static double[] centroDaCelula(double lat, double lon, double ladoMetros) {
        double dLat = Math.toDegrees(ladoMetros / 1000.0 / RAIO_TERRA_KM);
        double latC = (Math.floor(lat / dLat) + 0.5) * dLat;
        double dLon = dLat / Math.max(Math.cos(Math.toRadians(latC)), 1e-6);
        double lonC = (Math.floor(lon / dLon) + 0.5) * dLon;
        return new double[]{latC, lonC};
    }
}
