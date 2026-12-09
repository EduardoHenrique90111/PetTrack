package br.com.faro.geo;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

/**
 * Busca de endereços para o mapa do PetTrack.
 *
 * <ul>
 *   <li><b>Sugestões enquanto a pessoa digita:</b> Photon (komoot), que tolera erros de digitação e
 *   dá preferência ao que está perto do mapa. O Nominatim proíbe uso em autocompletar.</li>
 *   <li><b>Busca completa (Enter):</b> CEP pelo ViaCEP, depois Nominatim com o endereço separado em
 *   rua, número, cidade e estado, e o Photon junto para cobrir nomes de lugares e erros.</li>
 *   <li><b>Endereço de um ponto:</b> Nominatim reverso, para mostrar "Perto de: Rua X, 123".</li>
 * </ul>
 * Tudo passa pelo servidor: assim o PetTrack se identifica como pedem esses serviços, guarda as
 * respostas em cache e respeita o limite de 1 pedido por segundo do Nominatim.
 */
@Service
public class ServicoEndereco {
    private static final Logger log = LoggerFactory.getLogger(ServicoEndereco.class);
    private static final int MAX_RESULTADOS = 8;
    private static final int MAX_CHAMADAS_NOMINATIM = 3;
    private static final String CAIXA_BRASIL = "-74.1,-34.0,-28.6,5.4";

    private final String nominatim;
    private final String photon;
    private final String viacep;
    private final String agente;
    private final String email;
    private final long intervaloNominatimNanos;
    private final HttpClient http;
    private final ObjectMapper json = new ObjectMapper();
    private final Cache<String, List<Lugar>> cacheBusca = new Cache<>(400, Duration.ofHours(12));
    private final Cache<String, Optional<Lugar>> cacheReverso = new Cache<>(800, Duration.ofHours(12));
    private final Cache<String, Optional<JsonNode>> cacheCep = new Cache<>(400, Duration.ofDays(1));

    private final Object vezNominatim = new Object();
    private long proximaChamadaNominatim = 0;

    public ServicoEndereco(@Value("${pettrack.geo.nominatim-url:https://nominatim.openstreetmap.org}") String nominatim,
                           @Value("${pettrack.geo.photon-url:https://photon.komoot.io}") String photon,
                           @Value("${pettrack.geo.viacep-url:https://viacep.com.br}") String viacep,
                           @Value("${pettrack.url-publica:http://localhost:8080}") String urlPublica,
                           @Value("${pettrack.geo.email:}") String email,
                           @Value("${pettrack.geo.intervalo-nominatim-ms:1100}") long intervaloNominatimMs) {
        this.nominatim = semBarraNoFim(nominatim);
        this.photon = semBarraNoFim(photon);
        this.viacep = semBarraNoFim(viacep);
        this.agente = "PetTrack/1.0 (+" + urlPublica + ")";
        this.email = email == null ? "" : email.strip();
        this.intervaloNominatimNanos = Math.max(0, intervaloNominatimMs) * 1_000_000L;
        this.http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5))
                .followRedirects(HttpClient.Redirect.NORMAL).build();
    }

    /* ------------------------------------------------------------------ sugestões */

    /** Sugestões rápidas para a lista que aparece enquanto a pessoa digita. Nunca lança erro. */
    public List<Lugar> sugerir(String texto, Double lat, Double lon) {
        String q = texto == null ? "" : texto.strip();
        if (q.length() < 3) return List.of();
        String chave = "s|" + EnderecoBr.simplificar(q) + "|" + regiao(lat, lon);
        List<Lugar> guardado = cacheBusca.get(chave);
        if (guardado != null) return guardado;

        EnderecoBr.Consulta c = EnderecoBr.interpretar(q);
        List<Lugar> lista = new ArrayList<>();
        try {
            if (c.cep() != null && c.cep().equals(EnderecoBr.cep(q)) && c.soCep()) {
                lista.addAll(viaCep(c, lat, lon));
            } else {
                String texto2 = c.textoLimpo().isBlank() ? q : c.textoLimpo();
                lista.addAll(photon(texto2, lat, lon, 6));
                if (lista.isEmpty() && !texto2.equals(q)) lista.addAll(photon(q, lat, lon, 6));
            }
        } catch (IOException e) {
            log.debug("Sugestões de endereço indisponíveis: {}", e.getMessage());
            return List.of();
        }
        List<Lugar> fim = semRepetidos(lista);
        cacheBusca.put(chave, fim);
        return fim;
    }

    /* ------------------------------------------------------------------ busca completa */

    /** Busca completa, usada quando a pessoa aperta Enter ou "Ir". */
    public List<Lugar> buscar(String texto, Double lat, Double lon) {
        String q = texto == null ? "" : texto.strip();
        if (q.length() < 2) return List.of();
        String chave = "b|" + EnderecoBr.simplificar(q) + "|" + regiao(lat, lon);
        List<Lugar> guardado = cacheBusca.get(chave);
        if (guardado != null) return guardado;

        EnderecoBr.Consulta c = EnderecoBr.interpretar(q);
        boolean algumRespondeu = false;
        boolean algumFalhou = false;

        if (c.cep() != null) {
            try {
                Optional<JsonNode> cep = consultarCep(c.cep());
                algumRespondeu = true;
                if (cep.isPresent()) {
                    JsonNode v = cep.get();
                    c = c.completar(v.path("logradouro").asText(""), v.path("bairro").asText(""),
                            v.path("localidade").asText(""), v.path("uf").asText(""));
                }
            } catch (IOException e) {
                algumFalhou = true;
            }
        }

        // O Photon roda em paralelo enquanto o Nominatim espera a vez.
        String textoPhoton = c.textoLimpo().isBlank() ? (c.soCep() ? null : q) : c.textoLimpo();
        CompletableFuture<List<Lugar>> doPhoton = textoPhoton == null ? CompletableFuture.completedFuture(List.of())
                : CompletableFuture.supplyAsync(() -> {
                    try {
                        return photon(textoPhoton, lat, lon, MAX_RESULTADOS);
                    } catch (IOException e) {
                        return null;
                    }
                });

        List<Lugar> doNominatim = new ArrayList<>();
        int chamadas = 0;
        try {
            if (c.temRua() && c.cidade() != null) {
                chamadas++;
                doNominatim.addAll(nominatimEstruturado(c, true, lat, lon));
                if (doNominatim.isEmpty() && c.numero() != null) {
                    chamadas++;
                    doNominatim.addAll(nominatimEstruturado(c, false, lat, lon));
                }
            }
            for (String variante : c.variantes()) {
                if (!doNominatim.isEmpty() || chamadas >= MAX_CHAMADAS_NOMINATIM) break;
                chamadas++;
                doNominatim.addAll(nominatimLivre(variante, lat, lon));
            }
            if (chamadas > 0) algumRespondeu = true;
        } catch (IOException e) {
            log.warn("Nominatim indisponível: {}", e.toString());
            algumFalhou = true;
        }

        List<Lugar> photonLista = doPhoton.join();
        if (photonLista == null) {
            algumFalhou = true;
            photonLista = List.of();
        } else if (textoPhoton != null) {
            algumRespondeu = true;
        }

        // Com rua ou CEP, o resultado do Nominatim (endereço separado em partes) vem primeiro.
        // Para nomes de lugares ("Unilasalle", "Parque da Redenção") o Photon costuma acertar
        // melhor e vem na frente.
        List<Lugar> todos = new ArrayList<>();
        if (c.temRua() || c.cep() != null) {
            todos.addAll(doNominatim);
            todos.addAll(photonLista);
        } else {
            todos.addAll(photonLista);
            todos.addAll(doNominatim);
        }
        if (c.numero() != null) {
            String numero = c.numero();
            todos.sort(Comparator.comparing(l -> !temNumero(l, numero)));
        }
        List<Lugar> fim = semRepetidos(todos);

        if (fim.isEmpty() && !algumRespondeu) {
            throw new GeoIndisponivel("O serviço de endereços não respondeu agora. Tente de novo em instantes ou marque o ponto direto no mapa.");
        }
        if (!algumFalhou) cacheBusca.put(chave, fim);
        return fim;
    }

    /* ------------------------------------------------------------------ endereço de um ponto */

    /** Endereço aproximado de um ponto do mapa. Vazio se não souber ou se o serviço falhar. */
    public Optional<Lugar> endereco(double lat, double lon) {
        String chave = String.format(Locale.ROOT, "%.4f,%.4f", lat, lon);
        Optional<Lugar> guardado = cacheReverso.get(chave);
        if (guardado != null) return guardado;
        try {
            String url = nominatim + "/reverse?format=jsonv2&addressdetails=1&zoom=18&accept-language=pt-BR"
                    + "&lat=" + String.format(Locale.ROOT, "%.6f", lat) + "&lon=" + String.format(Locale.ROOT, "%.6f", lon)
                    + emailParam();
            JsonNode r = pedirNominatim(url);
            Optional<Lugar> lugar = r == null || r.has("error") ? Optional.empty() : Optional.ofNullable(deNominatim(r));
            lugar = lugar.map(l -> new Lugar(l.titulo(), l.detalhe(), lat, lon, null, l.precisao()));
            cacheReverso.put(chave, lugar);
            return lugar;
        } catch (IOException e) {
            log.debug("Endereço reverso indisponível: {}", e.getMessage());
            return Optional.empty();
        }
    }

    /* ------------------------------------------------------------------ provedores */

    private List<Lugar> viaCep(EnderecoBr.Consulta c, Double lat, Double lon) throws IOException {
        Optional<JsonNode> cep = consultarCep(c.cep());
        if (cep.isEmpty()) return List.of();
        JsonNode v = cep.get();
        EnderecoBr.Consulta completa = c.completar(v.path("logradouro").asText(""), v.path("bairro").asText(""),
                v.path("localidade").asText(""), v.path("uf").asText(""));
        String texto = completa.textoLimpo();
        List<Lugar> achados = photon(texto, lat, lon, 3);
        if (achados.isEmpty() && completa.cidade() != null) {
            achados = photon(completa.cidade() + ", " + completa.uf(), lat, lon, 1);
        }
        return achados;
    }

    private Optional<JsonNode> consultarCep(String cep) throws IOException {
        Optional<JsonNode> guardado = cacheCep.get(cep);
        if (guardado != null) return guardado;
        JsonNode r = pedir(viacep + "/ws/" + cep + "/json/", Duration.ofSeconds(6));
        Optional<JsonNode> v = r == null || r.path("erro").asBoolean(false) || r.path("erro").asText("").equals("true")
                ? Optional.empty() : Optional.of(r);
        cacheCep.put(cep, v);
        return v;
    }

    private List<Lugar> nominatimEstruturado(EnderecoBr.Consulta c, boolean comNumero, Double lat, Double lon) throws IOException {
        Map<String, String> p = new LinkedHashMap<>();
        p.put("street", c.ruaComNumero(comNumero));
        p.put("city", c.cidade());
        if (c.estado() != null) p.put("state", c.estado());
        p.put("country", "Brasil");
        String url = nominatim + "/search?format=jsonv2&addressdetails=1&limit=5&countrycodes=br&accept-language=pt-BR"
                + parametros(p) + vies(lat, lon) + emailParam();
        return listaNominatim(pedirNominatim(url));
    }

    private List<Lugar> nominatimLivre(String texto, Double lat, Double lon) throws IOException {
        String url = nominatim + "/search?format=jsonv2&addressdetails=1&limit=5&countrycodes=br&accept-language=pt-BR"
                + "&q=" + codificar(texto) + vies(lat, lon) + emailParam();
        return listaNominatim(pedirNominatim(url));
    }

    private List<Lugar> photon(String texto, Double lat, Double lon, int limite) throws IOException {
        StringBuilder url = new StringBuilder(photon + "/api/?q=" + codificar(texto) + "&limit=" + (limite + 4)
                + "&bbox=" + CAIXA_BRASIL);
        if (lat != null && lon != null) {
            url.append(String.format(Locale.ROOT, "&lat=%.5f&lon=%.5f&location_bias_scale=0.3", lat, lon));
        }
        JsonNode r = pedir(url.toString(), Duration.ofSeconds(6));
        List<Lugar> lista = new ArrayList<>();
        if (r == null) return lista;
        for (JsonNode f : r.path("features")) {
            JsonNode p = f.path("properties");
            String pais = p.path("countrycode").asText("");
            if (!pais.isEmpty() && !pais.equalsIgnoreCase("BR")) continue;
            Lugar l = dePhoton(f);
            if (l != null) lista.add(l);
            if (lista.size() >= limite) break;
        }
        return lista;
    }

    /* ------------------------------------------------------------------ conversão */

    private List<Lugar> listaNominatim(JsonNode r) {
        List<Lugar> lista = new ArrayList<>();
        if (r == null || !r.isArray()) return lista;
        for (JsonNode n : r) {
            Lugar l = deNominatim(n);
            if (l != null) lista.add(l);
        }
        return lista;
    }

    Lugar deNominatim(JsonNode n) {
        if (!n.hasNonNull("lat") || !n.hasNonNull("lon")) return null;
        JsonNode a = n.path("address");
        String rua = primeiro(a, "road", "pedestrian", "footway", "path", "residential", "square");
        String numero = texto(a, "house_number");
        String bairro = primeiro(a, "suburb", "neighbourhood", "quarter", "city_district", "hamlet", "borough");
        String cidade = primeiro(a, "city", "town", "village", "municipality");
        String uf = EnderecoBr.siglaDoEstado(texto(a, "ISO3166-2-lvl4"));
        if (uf == null) uf = EnderecoBr.siglaDoEstado(texto(a, "state"));
        String nome = texto(n, "name");
        String tipo = texto(n, "addresstype");
        if (tipo == null) tipo = texto(n, "type");
        String categoria = texto(n, "category");
        if (categoria == null) categoria = texto(n, "class");

        String precisao = precisaoNominatim(tipo, categoria, numero);
        String titulo;
        List<String> detalhe = new ArrayList<>();
        boolean lugarComNome = nome != null && !nome.equals(rua) && "lugar".equals(precisao);
        if (lugarComNome) {
            titulo = nome;
            if (rua != null) detalhe.add(numero != null ? rua + ", " + numero : rua);
        } else if (rua != null && ("numero".equals(precisao) || "rua".equals(precisao))) {
            titulo = numero != null ? rua + ", " + numero : rua;
        } else if ("bairro".equals(precisao)) {
            titulo = nome != null ? nome : bairro;
            bairro = null;
        } else if ("cidade".equals(precisao)) {
            titulo = nome != null ? nome : cidade;
            cidade = null;
        } else {
            titulo = nome != null ? nome : rua != null ? rua : primeiraParte(texto(n, "display_name"));
        }
        if (titulo == null) return null;
        if (bairro != null && !bairro.equals(titulo)) detalhe.add(bairro);
        detalhe.add(cidadeUf(cidade, uf));

        List<Double> caixa = null;
        JsonNode bb = n.path("boundingbox");
        if (bb.isArray() && bb.size() == 4 && !"numero".equals(precisao)) {
            caixa = List.of(bb.get(0).asDouble(), bb.get(2).asDouble(), bb.get(1).asDouble(), bb.get(3).asDouble());
        }
        return new Lugar(titulo, juntar(detalhe), n.get("lat").asDouble(), n.get("lon").asDouble(), caixa, precisao);
    }

    Lugar dePhoton(JsonNode f) {
        JsonNode coords = f.path("geometry").path("coordinates");
        if (!coords.isArray() || coords.size() < 2) return null;
        JsonNode p = f.path("properties");
        String nome = texto(p, "name");
        String rua = texto(p, "street");
        String numero = texto(p, "housenumber");
        String bairro = primeiro(p, "district", "locality");
        String cidade = texto(p, "city");
        if (cidade == null) cidade = texto(p, "county");
        String uf = EnderecoBr.siglaDoEstado(texto(p, "state"));
        String tipo = p.path("type").asText("");
        String chaveOsm = p.path("osm_key").asText("");

        String precisao = switch (tipo) {
            case "house" -> numero != null && (nome == null || chaveOsm.equals("place") || chaveOsm.equals("building")) ? "numero" : "lugar";
            case "street" -> "rua";
            case "district", "locality" -> "bairro";
            case "city", "county" -> "cidade";
            default -> "lugar";
        };
        if (chaveOsm.equals("highway")) precisao = "rua";
        if (chaveOsm.equals("place") && List.of("suburb", "neighbourhood", "quarter").contains(p.path("osm_value").asText(""))) {
            precisao = "bairro";
        }

        String titulo;
        List<String> detalhe = new ArrayList<>();
        switch (precisao) {
            case "numero" -> titulo = (rua != null ? rua : nome) + ", " + numero;
            case "rua" -> titulo = nome != null ? nome : rua;
            case "bairro" -> { titulo = nome; bairro = null; }
            case "cidade" -> { titulo = nome; cidade = null; }
            default -> {
                titulo = nome != null ? nome : rua;
                if (rua != null && !rua.equals(titulo)) detalhe.add(numero != null ? rua + ", " + numero : rua);
            }
        }
        if (titulo == null) return null;
        if (bairro != null && !bairro.equals(titulo)) detalhe.add(bairro);
        detalhe.add(cidadeUf(cidade, uf));

        List<Double> caixa = null;
        JsonNode ext = p.path("extent");
        if (ext.isArray() && ext.size() == 4 && !"numero".equals(precisao)) {
            // Photon: [oeste, norte, leste, sul]
            caixa = List.of(ext.get(3).asDouble(), ext.get(0).asDouble(), ext.get(1).asDouble(), ext.get(2).asDouble());
        }
        return new Lugar(titulo, juntar(detalhe), coords.get(1).asDouble(), coords.get(0).asDouble(), caixa, precisao);
    }

    private static String precisaoNominatim(String tipo, String categoria, String numero) {
        if (numero != null && (tipo == null || List.of("house", "building", "place", "residential").contains(tipo)
                || "building".equals(categoria) || "place".equals(categoria))) return "numero";
        if (tipo == null) return "lugar";
        return switch (tipo) {
            case "road", "street", "pedestrian", "residential", "footway", "path", "square" -> "rua";
            case "suburb", "neighbourhood", "quarter", "city_district", "hamlet", "borough", "isolated_dwelling" -> "bairro";
            case "city", "town", "village", "municipality", "county", "state_district" -> "cidade";
            default -> "highway".equals(categoria) ? "rua" : "lugar";
        };
    }

    /* ------------------------------------------------------------------ HTTP */

    private JsonNode pedirNominatim(String url) throws IOException {
        esperarVezNominatim();
        return pedir(url, Duration.ofSeconds(8));
    }

    private void esperarVezNominatim() throws IOException {
        if (intervaloNominatimNanos == 0) return;
        long espera;
        synchronized (vezNominatim) {
            long agora = System.nanoTime();
            long inicio = Math.max(agora, proximaChamadaNominatim);
            proximaChamadaNominatim = inicio + intervaloNominatimNanos;
            espera = inicio - agora;
        }
        if (espera > 6_000_000_000L) throw new IOException("fila do Nominatim cheia");
        if (espera > 0) {
            try {
                Thread.sleep(Duration.ofNanos(espera));
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IOException("interrompido");
            }
        }
    }

    private JsonNode pedir(String url, Duration tempo) throws IOException {
        HttpRequest req = HttpRequest.newBuilder(URI.create(url)).timeout(tempo)
                .header("User-Agent", agente)
                .header("Accept", "application/json")
                .header("Accept-Language", "pt-BR,pt;q=0.9")
                .GET().build();
        try {
            HttpResponse<String> resp = http.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (resp.statusCode() == 404 || resp.statusCode() == 400) return null;
            if (resp.statusCode() != 200) throw new IOException("HTTP " + resp.statusCode() + " em " + URI.create(url).getHost());
            return json.readTree(resp.body());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("interrompido");
        } catch (IOException e) {
            throw e;
        } catch (RuntimeException e) {
            throw new IOException(e.getMessage(), e);
        }
    }

    /* ------------------------------------------------------------------ utilidades */

    private String emailParam() {
        return email.isEmpty() ? "" : "&email=" + codificar(email);
    }

    private static String vies(Double lat, Double lon) {
        if (lat == null || lon == null) return "";
        // Prefere (sem obrigar) resultados num quadrado de ~110 km em volta do mapa.
        return String.format(Locale.ROOT, "&viewbox=%.4f,%.4f,%.4f,%.4f", lon - .5, lat + .5, lon + .5, lat - .5);
    }

    private static String regiao(Double lat, Double lon) {
        return lat == null || lon == null ? "-" : String.format(Locale.ROOT, "%.1f,%.1f", lat, lon);
    }

    private static String parametros(Map<String, String> p) {
        return p.entrySet().stream().filter(e -> e.getValue() != null)
                .map(e -> "&" + e.getKey() + "=" + codificar(e.getValue())).collect(Collectors.joining());
    }

    private static String codificar(String s) {
        return URLEncoder.encode(s, StandardCharsets.UTF_8);
    }

    private static String semBarraNoFim(String s) {
        return s.replaceAll("/+$", "");
    }

    private static String texto(JsonNode n, String campo) {
        JsonNode v = n.get(campo);
        if (v == null || v.isNull()) return null;
        String t = v.asText("").strip();
        return t.isEmpty() ? null : t;
    }

    private static String primeiro(JsonNode n, String... campos) {
        for (String c : campos) {
            String t = texto(n, c);
            if (t != null) return t;
        }
        return null;
    }

    private static String cidadeUf(String cidade, String uf) {
        if (cidade == null) return uf;
        return uf == null ? cidade : cidade + " - " + uf;
    }

    private static String juntar(List<String> partes) {
        return partes.stream().filter(s -> s != null && !s.isBlank()).collect(Collectors.joining(", "));
    }

    private static String primeiraParte(String s) {
        if (s == null) return null;
        int i = s.indexOf(',');
        return i < 0 ? s : s.substring(0, i);
    }

    private static boolean temNumero(Lugar l, String numero) {
        return "numero".equals(l.precisao()) && l.titulo().endsWith(", " + numero);
    }

    private static List<Lugar> semRepetidos(List<Lugar> lista) {
        List<Lugar> fim = new ArrayList<>();
        for (Lugar l : lista) {
            boolean repetido = fim.stream().anyMatch(o ->
                    (EnderecoBr.simplificar(o.titulo()).equals(EnderecoBr.simplificar(l.titulo()))
                            && (EnderecoBr.simplificar(o.detalhe()).equals(EnderecoBr.simplificar(l.detalhe()))
                            || metros(o, l) < 300))
                            || metros(o, l) < 15);
            if (!repetido) fim.add(l);
            if (fim.size() >= MAX_RESULTADOS) break;
        }
        return fim;
    }

    private static double metros(Lugar a, Lugar b) {
        double dLat = Math.toRadians(b.latitude() - a.latitude());
        double dLon = Math.toRadians(b.longitude() - a.longitude()) * Math.cos(Math.toRadians((a.latitude() + b.latitude()) / 2));
        return Math.sqrt(dLat * dLat + dLon * dLon) * 6_371_000;
    }

    /** Cache pequeno em memória, com limite de itens e validade. */
    static final class Cache<K, V> {
        private record Item<V>(V valor, long expira) {}

        private final LinkedHashMap<K, Item<V>> mapa;
        private final long validadeMs;

        Cache(int maximo, Duration validade) {
            this.validadeMs = validade.toMillis();
            this.mapa = new LinkedHashMap<>(64, .75f, true) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<K, Item<V>> e) {
                    return size() > maximo;
                }
            };
        }

        synchronized V get(K chave) {
            Item<V> i = mapa.get(chave);
            if (i == null) return null;
            if (i.expira() < System.currentTimeMillis()) {
                mapa.remove(chave);
                return null;
            }
            return i.valor();
        }

        synchronized void put(K chave, V valor) {
            mapa.put(chave, new Item<>(valor, System.currentTimeMillis() + validadeMs));
        }
    }
}
