package br.com.faro;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

/** Fotos sintéticas para testes: um "animal" elíptico sobre um fundo liso. */
public final class FotosSinteticas {

    private FotosSinteticas() {}

    public static BufferedImage animal(Color fundo, Color corpo, Color mancha, int largura, int altura) {
        BufferedImage img = new BufferedImage(largura, altura, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(fundo);
        g.fillRect(0, 0, largura, altura);
        int s = Math.min(largura, altura);
        int cx = largura / 2, cy = altura / 2, rx = (int) (s * 0.32), ry = (int) (s * 0.24);
        g.setColor(corpo);
        g.fillOval(cx - rx, cy - ry, 2 * rx, 2 * ry);
        if (mancha != null) {   // metade direita de outra cor: bicolor
            g.setClip(cx, 0, largura, altura);
            g.setColor(mancha);
            g.fillOval(cx - rx, cy - ry, 2 * rx, 2 * ry);
            g.setClip(null);
        }
        g.dispose();
        return img;
    }

    public static byte[] png(BufferedImage img) {
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            ImageIO.write(img, "png", out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    public static final Color GRAMA = new Color(90, 140, 70);
    public static final Color CALCADA = new Color(170, 170, 165);
    public static final Color CARAMELO = new Color(195, 140, 70);
    public static final Color PRETO = new Color(25, 22, 20);
    public static final Color BRANCO = new Color(235, 232, 225);
}
