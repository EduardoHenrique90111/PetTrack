package br.com.faro.servico;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.util.HtmlUtils;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

@Component
public class ModelosEmail {
    public record Email(String assunto, String texto, String html) {}

    private final String urlPublica;

    public ModelosEmail(@Value("${pettrack.url-publica:http://localhost:8080}") String urlPublica) {
        this.urlPublica = urlPublica.endsWith("/") ? urlPublica.substring(0, urlPublica.length() - 1) : urlPublica;
    }

    public String urlPublica() {
        return urlPublica;
    }

    public Email codigo(String nome, String email, String codigo, int minutos) {
        String link = urlPublica + "/#/confirmar?email=" + URLEncoder.encode(email, StandardCharsets.UTF_8)
                + "&codigo=" + codigo;
        String ola = nome == null || nome.isBlank() ? "Olá!" : "Olá, " + nome.trim() + "!";
        String texto = ola + "\n\n"
                + "Seu código de acesso ao PetTrack é: " + codigo + "\n\n"
                + "Ele vale por " + minutos + " minutos. Você também pode confirmar que é você abrindo este link:\n"
                + link + "\n\n"
                + "Se não foi você que pediu, ignore esta mensagem: ninguém entra na sua conta sem este código.\n\n"
                + "PetTrack · reencontro de pets";
        String html = moldura("""
                <p style="margin:0 0 12px">%s</p>
                <p style="margin:0 0 16px">Use este código para confirmar que é você e entrar no PetTrack:</p>
                <p style="margin:0 0 18px;font-size:32px;font-weight:800;letter-spacing:8px;font-family:Consolas,Menlo,monospace;color:#0b5d3b">%s</p>
                <p style="margin:0 0 20px"><a href="%s" style="display:inline-block;background:#0b5d3b;color:#ffffff;text-decoration:none;font-weight:700;padding:12px 20px;border-radius:10px">Confirmar que sou eu</a></p>
                <p style="margin:0 0 6px;color:#5b6862;font-size:13px">O código vale por %d minutos.</p>
                <p style="margin:0;color:#5b6862;font-size:13px">Se não foi você que pediu, ignore esta mensagem: ninguém entra na sua conta sem este código.</p>
                """.formatted(HtmlUtils.htmlEscape(ola), codigo, HtmlUtils.htmlEscape(link), minutos));
        return new Email("Seu código do PetTrack: " + codigo, texto, html);
    }

    public Email aviso(String mensagem, String caminho) {
        return aviso("PetTrack: novo aviso", mensagem, caminho);
    }

    public Email aviso(String assunto, String mensagem, String caminho) {
        String link = urlPublica + "/#/" + (caminho == null ? "painel" : caminho);
        String texto = mensagem + "\n\nAbra o PetTrack: " + link + "\n\nPetTrack · reencontro de pets";
        String html = moldura("""
                <p style="margin:0 0 18px">%s</p>
                <p style="margin:0"><a href="%s" style="display:inline-block;background:#0b5d3b;color:#ffffff;text-decoration:none;font-weight:700;padding:12px 20px;border-radius:10px">Abrir o PetTrack</a></p>
                """.formatted(HtmlUtils.htmlEscape(mensagem), HtmlUtils.htmlEscape(link)));
        return new Email(assunto, texto, html);
    }

    private static String moldura(String corpo) {
        return """
                <!doctype html><html lang="pt-BR"><body style="margin:0;background:#f3f5f4;font-family:Arial,Helvetica,sans-serif;color:#15211b">
                <table role="presentation" width="100%%" cellpadding="0" cellspacing="0" style="padding:24px 12px"><tr><td align="center">
                <table role="presentation" width="100%%" cellpadding="0" cellspacing="0" style="max-width:480px;background:#ffffff;border:1px solid #e3e8e5;border-radius:16px;padding:24px">
                <tr><td style="font-size:18px;font-weight:800;padding-bottom:14px">🐾 PetTrack</td></tr>
                <tr><td style="font-size:15px;line-height:1.5">%s</td></tr>
                </table>
                <p style="color:#5b6862;font-size:12px;margin:14px 0 0">Você recebeu este e-mail porque ele foi usado no PetTrack.</p>
                </td></tr></table></body></html>
                """.formatted(corpo);
    }
}
