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

@Component
public class MetadadosFoto {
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
            return new Dados(null, null, null);
        }
    }
}
