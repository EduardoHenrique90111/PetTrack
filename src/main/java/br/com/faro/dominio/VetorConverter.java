package br.com.faro.dominio;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

import java.util.Arrays;
import java.util.stream.Collectors;

/**
 * Guarda vetores (embedding, assinatura de cor) como texto separado por vírgulas.
 * Em produção com Postgres, o embedding deve ir para uma coluna pgvector.
 */
@Converter
public class VetorConverter implements AttributeConverter<double[], String> {

    @Override
    public String convertToDatabaseColumn(double[] v) {
        if (v == null) return null;
        return Arrays.stream(v).mapToObj(x -> Float.toString((float) x)).collect(Collectors.joining(","));
    }

    @Override
    public double[] convertToEntityAttribute(String s) {
        if (s == null || s.isBlank()) return null;
        return Arrays.stream(s.split(",")).mapToDouble(Double::parseDouble).toArray();
    }
}
