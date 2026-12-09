package br.com.faro.dominio;

import br.com.faro.seguranca.CifraEmail;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/** Grava o e-mail cifrado no banco e devolve o texto puro para o código. */
@Converter
public class EmailCifrado implements AttributeConverter<String, String> {
    @Override
    public String convertToDatabaseColumn(String email) {
        return email == null ? null : CifraEmail.atual().cifrar(email);
    }

    @Override
    public String convertToEntityAttribute(String valor) {
        return valor == null ? null : CifraEmail.atual().decifrar(valor);
    }
}
