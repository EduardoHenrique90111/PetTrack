package br.com.faro.imagem;

/** Conversão sRGB (0-255) para CIELAB (D65). A distância euclidiana em Lab aproxima o ΔE76. */
public final class CorLab {

    private CorLab() {}

    public static double[] deRgb(int r, int g, int b) {
        double rl = linear(r / 255.0), gl = linear(g / 255.0), bl = linear(b / 255.0);
        double x = (0.4124 * rl + 0.3576 * gl + 0.1805 * bl) / 0.95047;
        double y = (0.2126 * rl + 0.7152 * gl + 0.0722 * bl);
        double z = (0.0193 * rl + 0.1192 * gl + 0.9505 * bl) / 1.08883;
        double fx = f(x), fy = f(y), fz = f(z);
        return new double[]{116 * fy - 16, 500 * (fx - fy), 200 * (fy - fz)};
    }

    public static double distancia(double[] a, double[] b) {
        double d0 = a[0] - b[0], d1 = a[1] - b[1], d2 = a[2] - b[2];
        return Math.sqrt(d0 * d0 + d1 * d1 + d2 * d2);
    }

    private static double linear(double c) {
        return c <= 0.04045 ? c / 12.92 : Math.pow((c + 0.055) / 1.055, 2.4);
    }

    private static double f(double t) {
        return t > 0.008856 ? Math.cbrt(t) : 7.787 * t + 16.0 / 116.0;
    }
}
