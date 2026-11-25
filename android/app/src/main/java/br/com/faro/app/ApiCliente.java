package br.com.faro.app;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.UUID;

/** Chamadas HTTP ao backend do PetTrack. Rode sempre fora da thread principal. */
public class ApiCliente {

    private final String base;

    public ApiCliente(Context c) {
        this.base = Preferencias.servidor(c);
    }

    public String get(String caminho) throws IOException {
        HttpURLConnection con = abrir(caminho);
        return ler(con);
    }

    public String postJson(String caminho, JSONObject corpo) throws IOException {
        HttpURLConnection con = abrir(caminho);
        con.setRequestMethod("POST");
        con.setDoOutput(true);
        con.setRequestProperty("Content-Type", "application/json; charset=utf-8");
        try (OutputStream out = con.getOutputStream()) {
            out.write(corpo.toString().getBytes(StandardCharsets.UTF_8));
        }
        return ler(con);
    }

    /** Envia um formulário multipart com a foto e os campos de texto. */
    public String postMultipart(String caminho, Map<String, String> campos, byte[] foto, String tipoFoto) throws IOException {
        String limite = "----pettrack" + UUID.randomUUID();
        HttpURLConnection con = abrir(caminho);
        con.setRequestMethod("POST");
        con.setDoOutput(true);
        con.setRequestProperty("Content-Type", "multipart/form-data; boundary=" + limite);
        try (OutputStream out = con.getOutputStream()) {
            for (Map.Entry<String, String> e : campos.entrySet()) {
                if (e.getValue() == null || e.getValue().isEmpty()) continue;
                escrever(out, "--" + limite + "\r\n");
                escrever(out, "Content-Disposition: form-data; name=\"" + e.getKey() + "\"\r\n\r\n");
                escrever(out, e.getValue() + "\r\n");
            }
            escrever(out, "--" + limite + "\r\n");
            escrever(out, "Content-Disposition: form-data; name=\"foto\"; filename=\"foto.jpg\"\r\n");
            escrever(out, "Content-Type: " + tipoFoto + "\r\n\r\n");
            out.write(foto);
            escrever(out, "\r\n--" + limite + "--\r\n");
        }
        return ler(con);
    }

    public Bitmap baixarImagem(String caminho) throws IOException {
        HttpURLConnection con = abrir(caminho);
        try (InputStream in = con.getInputStream()) {
            BitmapFactory.Options op = new BitmapFactory.Options();
            op.inSampleSize = 2;
            return BitmapFactory.decodeStream(in, null, op);
        } finally {
            con.disconnect();
        }
    }

    public static String codificar(String s) {
        try {
            return URLEncoder.encode(s, "UTF-8");
        } catch (Exception e) {
            return s;
        }
    }

    private HttpURLConnection abrir(String caminho) throws IOException {
        HttpURLConnection con = (HttpURLConnection) new URL(base + caminho).openConnection();
        con.setConnectTimeout(10_000);
        con.setReadTimeout(60_000);
        con.setRequestProperty("Accept", "application/json");
        return con;
    }

    private static String ler(HttpURLConnection con) throws IOException {
        try {
            int status = con.getResponseCode();
            InputStream in = status >= 400 ? con.getErrorStream() : con.getInputStream();
            String corpo = in == null ? "" : lerTudo(in);
            if (status >= 400) {
                String detalhe = corpo;
                try {
                    detalhe = new JSONObject(corpo).optString("detail", corpo);
                } catch (Exception ignorado) {
                    // corpo não é JSON
                }
                throw new IOException(detalhe.isEmpty() ? "Erro " + status : detalhe);
            }
            return corpo;
        } finally {
            con.disconnect();
        }
    }

    private static String lerTudo(InputStream in) throws IOException {
        ByteArrayOutputStream buf = new ByteArrayOutputStream();
        byte[] b = new byte[8192];
        int n;
        while ((n = in.read(b)) > 0) buf.write(b, 0, n);
        in.close();
        return buf.toString("UTF-8");
    }

    private static void escrever(OutputStream out, String s) throws IOException {
        out.write(s.getBytes(StandardCharsets.UTF_8));
    }
}
