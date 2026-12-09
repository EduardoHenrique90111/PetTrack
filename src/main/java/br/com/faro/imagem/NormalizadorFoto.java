package br.com.faro.imagem;

import com.drew.imaging.ImageMetadataReader;
import com.drew.metadata.Metadata;
import com.drew.metadata.exif.ExifIFD0Directory;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageInputStream;
import javax.imageio.stream.ImageOutputStream;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Iterator;

public class NormalizadorFoto {
    public static final long MAX_PIXELS_PADRAO = 40_000_000L;
    private static final float QUALIDADE_JPEG = 0.9f;

    private final long maxPixels;

    public NormalizadorFoto(long maxPixels) {
        this.maxPixels = maxPixels;
    }

    public record FotoNormalizada(BufferedImage imagem, byte[] jpeg) {}

    public FotoNormalizada normalizar(byte[] original) throws IOException {
        BufferedImage img = decodificarComLimite(original);
        img = orientar(img, orientacaoExif(original));
        return new FotoNormalizada(img, jpegSemMetadados(img));
    }

    BufferedImage decodificarComLimite(byte[] bytes) throws IOException {
        try (ImageInputStream in = ImageIO.createImageInputStream(new ByteArrayInputStream(bytes))) {
            Iterator<ImageReader> leitores = in == null ? null : ImageIO.getImageReaders(in);
            if (leitores == null || !leitores.hasNext()) throw invalida();
            ImageReader leitor = leitores.next();
            try {
                leitor.setInput(in, true, true);
                long pixels = (long) leitor.getWidth(0) * leitor.getHeight(0);
                if (pixels > maxPixels) {
                    throw new IllegalArgumentException(String.format(
                            "Foto grande demais (%d megapixels). O limite é %d.", pixels / 1_000_000, maxPixels / 1_000_000));
                }
                BufferedImage img = leitor.read(0);
                if (img == null) throw invalida();
                return img;
            } catch (IOException | RuntimeException e) {
                if (e instanceof IllegalArgumentException) throw e;
                throw invalida();
            } finally {
                leitor.dispose();
            }
        }
    }

    static int orientacaoExif(byte[] bytes) {
        try {
            Metadata md = ImageMetadataReader.readMetadata(new ByteArrayInputStream(bytes));
            ExifIFD0Directory d = md.getFirstDirectoryOfType(ExifIFD0Directory.class);
            if (d != null && d.containsTag(ExifIFD0Directory.TAG_ORIENTATION)) {
                return d.getInt(ExifIFD0Directory.TAG_ORIENTATION);
            }
        } catch (Exception e) {
        }
        return 1;
    }

    static BufferedImage orientar(BufferedImage src, int orientacao) {
        if (orientacao < 2 || orientacao > 8) return src;
        int w = src.getWidth(), h = src.getHeight();
        boolean troca = orientacao >= 5;
        int ow = troca ? h : w, oh = troca ? w : h;
        int[] px = src.getRGB(0, 0, w, h, null, 0, w);
        int[] out = new int[ow * oh];
        for (int y = 0; y < oh; y++) {
            for (int x = 0; x < ow; x++) {
                int sx, sy;
                switch (orientacao) {
                    case 2 -> { sx = w - 1 - x; sy = y; }
                    case 3 -> { sx = w - 1 - x; sy = h - 1 - y; }
                    case 4 -> { sx = x; sy = h - 1 - y; }
                    case 5 -> { sx = y; sy = x; }
                    case 6 -> { sx = y; sy = h - 1 - x; }
                    case 7 -> { sx = w - 1 - y; sy = h - 1 - x; }
                    default -> { sx = w - 1 - y; sy = x; }
                }
                out[y * ow + x] = px[sy * w + sx];
            }
        }
        BufferedImage img = new BufferedImage(ow, oh, BufferedImage.TYPE_INT_RGB);
        img.setRGB(0, 0, ow, oh, out, 0, ow);
        return img;
    }

    /** Recorta o centro da imagem num quadrado e reduz para lado x lado (para fotos de perfil). */
    public static BufferedImage quadrado(BufferedImage img, int lado) {
        int menor = Math.min(img.getWidth(), img.getHeight());
        int x = (img.getWidth() - menor) / 2, y = (img.getHeight() - menor) / 2;
        BufferedImage atual = img.getSubimage(x, y, menor, menor);
        int tamanho = menor;
        // Reduz em etapas de no máximo metade, para a foto não ficar serrilhada.
        do {
            tamanho = Math.max(lado, tamanho / 2);
            if (menor <= lado) tamanho = menor;
            BufferedImage menorImg = new BufferedImage(tamanho, tamanho, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = menorImg.createGraphics();
            g.setColor(Color.WHITE);
            g.fillRect(0, 0, tamanho, tamanho);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g.drawImage(atual, 0, 0, tamanho, tamanho, null);
            g.dispose();
            atual = menorImg;
        } while (tamanho > lado);
        return atual;
    }

    public static byte[] jpegSemMetadados(BufferedImage img) throws IOException {
        BufferedImage rgb = new BufferedImage(img.getWidth(), img.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = rgb.createGraphics();
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, rgb.getWidth(), rgb.getHeight());
        g.drawImage(img, 0, 0, null);
        g.dispose();
        ImageWriter escritor = ImageIO.getImageWritersByFormatName("jpg").next();
        ByteArrayOutputStream saida = new ByteArrayOutputStream();
        try (ImageOutputStream out = ImageIO.createImageOutputStream(saida)) {
            escritor.setOutput(out);
            ImageWriteParam p = escritor.getDefaultWriteParam();
            p.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
            p.setCompressionQuality(QUALIDADE_JPEG);
            escritor.write(null, new IIOImage(rgb, null, null), p);
        } finally {
            escritor.dispose();
        }
        return saida.toByteArray();
    }

    private static IllegalArgumentException invalida() {
        return new IllegalArgumentException("Arquivo não é uma imagem válida (use JPG ou PNG).");
    }
}
