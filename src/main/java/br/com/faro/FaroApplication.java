package br.com.faro;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@SpringBootApplication
public class FaroApplication {
    public static void main(String[] args) {
        liberarJavaNovo();
        usarBancoDaNuvem(System.getenv());
        SpringApplication.run(FaroApplication.class, args);
    }

    /**
     * O Hibernate usa o Byte Buddy, que nesta versão só conhece até o Java 23. Num Java mais novo
     * (como o openjdk-26 do IntelliJ) o servidor parava ao iniciar com "Java 26 (70) is not supported
     * by the current version of Byte Buddy". Este ajuste libera o Java novo.
     */
    static void liberarJavaNovo() {
        if (Runtime.version().feature() > 23 && System.getProperty("net.bytebuddy.experimental") == null) {
            System.setProperty("net.bytebuddy.experimental", "true");
        }
    }

    /**
     * Na hospedagem (Render), o banco vem na variável DATABASE_URL no formato que o Neon mostra:
     * postgresql://usuario:senha@host/banco?sslmode=require. Aqui ela vira a configuração JDBC.
     */
    static void usarBancoDaNuvem(Map<String, String> env) {
        String url = env.get("DATABASE_URL");
        if (url == null || url.isBlank() || System.getProperty("spring.datasource.url") != null
                || env.get("SPRING_DATASOURCE_URL") != null) return;
        JdbcNuvem j = converter(url.strip());
        System.setProperty("spring.datasource.url", j.url());
        if (j.usuario() != null) System.setProperty("spring.datasource.username", j.usuario());
        if (j.senha() != null) System.setProperty("spring.datasource.password", j.senha());
    }

    record JdbcNuvem(String url, String usuario, String senha) {}

    static JdbcNuvem converter(String databaseUrl) {
        URI u = URI.create(databaseUrl.replaceFirst("^postgres(ql)?://", "http://"));
        String usuario = null, senha = null;
        if (u.getRawUserInfo() != null) {
            String[] partes = u.getRawUserInfo().split(":", 2);
            usuario = URLDecoder.decode(partes[0], StandardCharsets.UTF_8);
            if (partes.length > 1) senha = URLDecoder.decode(partes[1], StandardCharsets.UTF_8);
        }
        List<String> params = new ArrayList<>();
        if (u.getRawQuery() != null) {
            for (String p : u.getRawQuery().split("&")) {
                if (p.isBlank()) continue;
                // O driver JDBC chama de channelBinding; o resto (sslmode etc.) tem o mesmo nome.
                params.add(p.startsWith("channel_binding=") ? "channelBinding=" + p.substring(16) : p);
            }
        }
        if (params.stream().noneMatch(p -> p.startsWith("sslmode="))) params.add("sslmode=require");
        String porta = u.getPort() > 0 ? ":" + u.getPort() : "";
        String jdbc = "jdbc:postgresql://" + u.getHost() + porta + u.getRawPath() + "?" + String.join("&", params);
        return new JdbcNuvem(jdbc, usuario, senha);
    }
}
