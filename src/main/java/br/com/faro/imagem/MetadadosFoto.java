package br.com.faro.imagem;

import com.drew.imaging.ImageMetadataReader;
import com.drew.lang.GeoLocation;
import com.drew.metadata.Metadata;
import com.drew.metadata.exif.ExifSubIFDDirectory;
import com.drew.metadata.exif.GpsDirectory;
import org.springframework.stereotype.Component;

import java.io.ByteArrayInputStream;
import java.time.Instant;
import java.util.Date;
import java.util.Optional;
import java.util.TimeZone;

/**
 * Lê do EXIF da foto o ponto GPS e a hora em que foi tirada (US03). Fotos tiradas pela câmera do
 * celular costumam ter os dois; fotos enviadas por WhatsApp ou redes sociais costumam perder.
 */
@Component
public class MetadadosFoto {

    /** Fuso usado quando o EXIF traz a hora sem fuso. SUPOSIÇÃO: horário de Brasília. */
    private static final TimeZone FUSO_PADRAO = TimeZone.getTimeZone("America/Sao_Paulo");

    public record Dados(Double latitude, Double longitude, Instant tiradaEm) {
        public boolean temLocal() {
            return latitude != null && longitude != null;
        }
    }

    public Dados ler(byte[] foto) {
        try {
            Metadata md = ImageMetadataReader.readMetadata(new ByteArrayInputStream(foto));
            Double lat = null, lon = null;
            GpsDirectory gps = md.getFirstDirectoryOfType(GpsDirectory.class);
            if (gps != null) {
                GeoLocation g = gps.getGeoLocation();
                if (g != null && !g.isZero()) {
                    lat = g.getLatitude();
                    lon = g.getLongitude();
                }
            }
            Instant quando = Optional.ofNullable(md.getFirstDirectoryOfType(ExifSubIFDDirectory.class))
                    .map(d -> d.getDateOriginal(FUSO_PADRAO))
                    .map(Date::toInstant)
                    .orElse(null);
            return new Dados(lat, lon, quando);
        } catch (Exception e) {
            return new Dados(null, null, null);   // sem EXIF legível: segue sem metadados
        }
    }
}
