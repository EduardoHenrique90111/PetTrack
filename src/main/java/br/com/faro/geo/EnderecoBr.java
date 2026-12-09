package br.com.faro.geo;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Entende endereços escritos do jeito brasileiro, como
 * "R. Victor Barreto, 2288 - Centro, Canoas - RS, 92010-000", e separa rua, número, bairro,
 * cidade, UF e CEP. Os serviços de mapa (OpenStreetMap) acertam muito mais quando recebem
 * essas partes separadas do que o texto inteiro com hífens, CEP e complemento.
 */
public final class EnderecoBr {
    private EnderecoBr() {}

    public static final Map<String, String> ESTADOS = Map.ofEntries(
            Map.entry("AC", "Acre"), Map.entry("AL", "Alagoas"), Map.entry("AP", "Amapá"),
            Map.entry("AM", "Amazonas"), Map.entry("BA", "Bahia"), Map.entry("CE", "Ceará"),
            Map.entry("DF", "Distrito Federal"), Map.entry("ES", "Espírito Santo"), Map.entry("GO", "Goiás"),
            Map.entry("MA", "Maranhão"), Map.entry("MT", "Mato Grosso"), Map.entry("MS", "Mato Grosso do Sul"),
            Map.entry("MG", "Minas Gerais"), Map.entry("PA", "Pará"), Map.entry("PB", "Paraíba"),
            Map.entry("PR", "Paraná"), Map.entry("PE", "Pernambuco"), Map.entry("PI", "Piauí"),
            Map.entry("RJ", "Rio de Janeiro"), Map.entry("RN", "Rio Grande do Norte"),
            Map.entry("RS", "Rio Grande do Sul"), Map.entry("RO", "Rondônia"), Map.entry("RR", "Roraima"),
            Map.entry("SC", "Santa Catarina"), Map.entry("SP", "São Paulo"), Map.entry("SE", "Sergipe"),
            Map.entry("TO", "Tocantins"));
    private static final Map<String, String> SIGLA_POR_NOME = new HashMap<>();
    static {
        ESTADOS.forEach((sigla, nome) -> SIGLA_POR_NOME.put(simplificar(nome), sigla));
    }

    private static final Pattern CEP = Pattern.compile("(?<!\\d)(\\d{2})\\.?(\\d{3})-?(\\d{3})(?!\\d)");
    private static final Pattern NUMERO = Pattern.compile(
            "^(?:n[º°o]?\\.?\\s*|num(?:ero|\\.)?\\s*|número\\s*)?(\\d{1,6}[a-z]?|s/?n)$", Pattern.CASE_INSENSITIVE);
    private static final Pattern NUMERO_NO_FIM = Pattern.compile(
            "^(.*[^\\d\\s])\\s+(?:n[º°o]?\\.?\\s*|n[º°o]\\s*)?(\\d{1,6}[a-z]?)$", Pattern.CASE_INSENSITIVE);
    private static final Pattern COMPLEMENTO = Pattern.compile(
            "^(?:apto?|apartamento|ap|bloco|bl|sala|sl|cj|conj|conjunto|andar|loja|lj|box|torre|casa|fundos|frente)\\.?"
                    + "(?:\\s*(?:\\d[\\w-]{0,5}|[a-z]))?$", Pattern.CASE_INSENSITIVE);
    private static final Pattern NUMERO_NO_MEIO = Pattern.compile(
            "^(.*[^\\d\\s])\\s+(?:n[º°o]?\\.?\\s*)?(\\d{1,6}[a-z]?)\\s+(\\p{L}.*)$", Pattern.CASE_INSENSITIVE);
    private static final Pattern UF_GRUDADA = Pattern.compile("/\\s*([A-Za-z]{2})\\b");
    private static final Pattern SEPARADOR = Pattern.compile("\\s+[-–—]\\s+|;|\\|");

    private static final List<String> TIPOS_DE_VIA = List.of(
            "rua", "avenida", "travessa", "alameda", "estrada", "rodovia", "praca", "largo", "beco", "viela",
            "servidao", "via", "ladeira", "passagem", "vila", "acesso", "caminho", "marginal", "viaduto", "quadra",
            "setor", "residencial", "condominio");

    private static final Map<String, String> ABREVIACOES = new HashMap<>();
    static {
        String[][] pares = {
                {"r", "Rua"}, {"av", "Avenida"}, {"avn", "Avenida"}, {"avda", "Avenida"}, {"tv", "Travessa"},
                {"trav", "Travessa"}, {"al", "Alameda"}, {"est", "Estrada"}, {"estr", "Estrada"}, {"rod", "Rodovia"},
                {"pc", "Praça"}, {"pç", "Praça"}, {"pça", "Praça"}, {"pca", "Praça"}, {"lgo", "Largo"}, {"lg", "Largo"},
                {"vl", "Vila"}, {"jd", "Jardim"}, {"jard", "Jardim"}, {"pq", "Parque"}, {"res", "Residencial"},
                {"cond", "Condomínio"}, {"dr", "Doutor"}, {"dra", "Doutora"}, {"prof", "Professor"},
                {"profa", "Professora"}, {"pres", "Presidente"}, {"cel", "Coronel"}, {"gal", "General"},
                {"gen", "General"}, {"mal", "Marechal"}, {"cap", "Capitão"}, {"ten", "Tenente"}, {"sto", "Santo"},
                {"sta", "Santa"}, {"sen", "Senador"}, {"dep", "Deputado"}, {"gov", "Governador"}, {"eng", "Engenheiro"},
                {"pe", "Padre"}, {"fr", "Frei"}, {"d", "Dom"}, {"nsa", "Nossa"}, {"sra", "Senhora"}};
        for (String[] p : pares) ABREVIACOES.put(p[0], p[1]);
    }

    /** O endereço separado em partes. Qualquer parte pode faltar. */
    public record Consulta(String original, String cep, String rua, String numero, String bairro, String cidade,
                           String uf, String nome) {

        public String estado() {
            return uf == null ? null : ESTADOS.get(uf);
        }

        public boolean temRua() {
            return rua != null;
        }

        public boolean soCep() {
            return cep != null && rua == null && bairro == null && cidade == null && nome == null;
        }

        /** Partes que o usuário não escreveu, preenchidas com o que veio do CEP. */
        public Consulta completar(String ruaCep, String bairroCep, String cidadeCep, String ufCep) {
            return new Consulta(original, cep,
                    rua != null ? rua : vazioNulo(ruaCep),
                    numero,
                    bairro != null ? bairro : vazioNulo(bairroCep),
                    cidade != null ? cidade : vazioNulo(cidadeCep),
                    uf != null ? uf : vazioNulo(ufCep),
                    nome);
        }

        /** Rua com número, como o Nominatim espera no campo "street". */
        public String ruaComNumero(boolean comNumero) {
            if (rua == null) return null;
            return comNumero && numero != null && !numero.toLowerCase(Locale.ROOT).startsWith("s") ? numero + " " + rua : rua;
        }

        /** Textos para tentar no Nominatim, do mais preciso ao mais genérico. */
        public List<String> variantes() {
            LinkedHashSet<String> v = new LinkedHashSet<>();
            String est = estado() != null ? ", " + estado() : "";
            String cid = cidade != null ? ", " + cidade + est : est;
            if (rua != null) {
                if (numero != null) v.add(rua + " " + numero + cid);
                if (bairro != null) v.add(rua + ", " + bairro + cid);
                v.add(rua + cid);
            }
            if (nome != null) {
                v.add(nome + (bairro != null ? ", " + bairro : "") + cid);
                if (bairro != null || cidade != null) v.add(nome + cid);
            }
            if (bairro != null && cidade != null) v.add(bairro + cid);
            if (cidade != null) v.add(cidade + est);
            if (v.isEmpty() && !textoLimpo().isBlank()) v.add(textoLimpo());
            return List.copyOf(v);
        }

        /** O texto sem CEP, complemento e abreviações, para buscas que aceitam texto livre. */
        public String textoLimpo() {
            List<String> partes = new ArrayList<>();
            if (nome != null) partes.add(nome);
            if (rua != null) partes.add(numero != null ? rua + " " + numero : rua);
            if (bairro != null) partes.add(bairro);
            if (cidade != null) partes.add(cidade);
            if (uf != null) partes.add(uf);
            return String.join(", ", partes);
        }
    }

    public static String cep(String texto) {
        if (texto == null) return null;
        Matcher m = CEP.matcher(texto);
        return m.find() ? m.group(1) + m.group(2) + m.group(3) : null;
    }

    public static String formatarCep(String cep) {
        return cep == null || cep.length() != 8 ? cep : cep.substring(0, 5) + "-" + cep.substring(5);
    }

    public static Consulta interpretar(String texto) {
        String original = texto == null ? "" : texto.strip().replaceAll("\\s+", " ");
        String resto = original;

        String cep = null;
        Matcher mc = CEP.matcher(resto);
        if (mc.find()) {
            cep = mc.group(1) + mc.group(2) + mc.group(3);
            resto = resto.substring(0, mc.start()) + "," + resto.substring(mc.end());
        }
        resto = resto.replaceAll("(?i)\\bcep\\b:?", ",");
        resto = UF_GRUDADA.matcher(resto).replaceAll(", $1");
        resto = SEPARADOR.matcher(resto).replaceAll(",");

        List<String> partes = new ArrayList<>();
        for (String p : resto.split(",")) {
            String t = p.strip().replaceAll("^[.\\-–]+|[.\\-–]+$", "").strip();
            if (!t.isEmpty()) partes.add(t);
        }

        String uf = null;
        String numero = null;
        List<String> sobra = new ArrayList<>();
        for (int i = 0; i < partes.size(); i++) {
            String t = partes.get(i);
            String simples = simplificar(t);
            if (simples.equals("brasil") || simples.equals("brazil")) continue;
            if (uf == null && i > 0 && t.length() == 2 && ESTADOS.containsKey(t.toUpperCase(Locale.ROOT))) {
                uf = t.toUpperCase(Locale.ROOT);
                continue;
            }
            if (uf == null && i > 0 && SIGLA_POR_NOME.containsKey(simples)) {
                uf = SIGLA_POR_NOME.get(simples);
                continue;
            }
            if (numero == null && !sobra.isEmpty()) {
                Matcher mn = NUMERO.matcher(t);
                if (mn.matches()) {
                    numero = mn.group(1).toUpperCase(Locale.ROOT).replace("/", "");
                    if (numero.startsWith("S")) numero = null;
                    continue;
                }
            }
            if (COMPLEMENTO.matcher(t).matches()) continue;
            if (uf == null && (i > 0 || !pareceVia(t))) {
                // "Canoas RS"
                int espaco = t.lastIndexOf(' ');
                if (espaco > 0) {
                    String fim = t.substring(espaco + 1);
                    boolean ultima = i == partes.size() - 1;
                    if (fim.length() == 2 && (ultima || fim.equals(fim.toUpperCase(Locale.ROOT)))
                            && ESTADOS.containsKey(fim.toUpperCase(Locale.ROOT))) {
                        uf = fim.toUpperCase(Locale.ROOT);
                        t = t.substring(0, espaco).strip();
                    }
                }
            }
            sobra.add(t);
        }

        String rua = null, bairro = null, cidade = null, nome = null;
        if (!sobra.isEmpty()) {
            String primeira = sobra.get(0);
            String cidadeNoTexto = null;
            if (numero == null) {
                Matcher mf = NUMERO_NO_FIM.matcher(primeira);
                Matcher mm = NUMERO_NO_MEIO.matcher(primeira);
                if (mf.matches() && pareceVia(mf.group(1)) && maisDeUmaPalavra(mf.group(1)) && !terminaEmKm(mf.group(1))) {
                    primeira = mf.group(1).strip();
                    numero = mf.group(2).toUpperCase(Locale.ROOT);
                } else if (sobra.size() == 1 && mm.matches() && pareceVia(mm.group(1)) && maisDeUmaPalavra(mm.group(1))
                        && !terminaEmKm(mm.group(1)) && !simplificar(mm.group(3)).matches("(de|da|do|das|dos|e) .*")) {
                    // "Av Paulista 1000 São Paulo": rua, número e cidade sem vírgulas
                    primeira = mm.group(1).strip();
                    numero = mm.group(2).toUpperCase(Locale.ROOT);
                    cidadeNoTexto = mm.group(3).strip();
                }
            }
            primeira = expandir(primeira, true);
            boolean via = pareceVia(primeira) || numero != null;
            List<String> depois = sobra.subList(1, sobra.size()).stream().map(s -> expandir(s, false)).toList();
            if (via) rua = primeira;
            else if (depois.isEmpty()) nome = primeira;
            else if (depois.size() == 1) {
                bairro = primeira;
            } else {
                nome = primeira;
            }
            if (cidadeNoTexto != null) cidade = cidadeNoTexto;
            if (!depois.isEmpty()) {
                cidade = depois.get(depois.size() - 1);
                if (depois.size() >= 2 && bairro == null) bairro = depois.get(depois.size() - 2);
            }
        }
        return new Consulta(original, cep, rua, numero, bairro, cidade, uf, nome);
    }

    /** "sao joao" e "São João" viram a mesma coisa. */
    public static String simplificar(String s) {
        if (s == null) return "";
        return Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9 ]", " ").replaceAll("\\s+", " ").strip();
    }

    public static String siglaDoEstado(String nomeOuSigla) {
        if (nomeOuSigla == null) return null;
        String t = nomeOuSigla.strip();
        if (t.toUpperCase(Locale.ROOT).startsWith("BR-")) t = t.substring(3);
        if (t.length() == 2 && ESTADOS.containsKey(t.toUpperCase(Locale.ROOT))) return t.toUpperCase(Locale.ROOT);
        return SIGLA_POR_NOME.get(simplificar(t));
    }

    private static boolean maisDeUmaPalavra(String texto) {
        return texto.strip().contains(" ");
    }

    private static boolean terminaEmKm(String texto) {
        return simplificar(texto).endsWith(" km");
    }

    private static boolean pareceVia(String texto) {
        String primeira = simplificar(expandir(texto, true)).split(" ")[0];
        return TIPOS_DE_VIA.contains(primeira) || primeira.matches("br|rs|sp|sc|pr|mg|rj|ba|go|df|es");
    }

    /** "R. Gal. Osório" vira "Rua General Osório". */
    static String expandir(String texto, boolean inicioDeRua) {
        String[] palavras = texto.split(" ");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < palavras.length; i++) {
            String p = palavras[i];
            String chave = p.toLowerCase(Locale.ROOT);
            boolean temPonto = chave.endsWith(".");
            if (temPonto) chave = chave.substring(0, chave.length() - 1);
            String troca = ABREVIACOES.get(chave);
            boolean ambigua = chave.equals("r") || chave.equals("d") || chave.equals("al") || chave.equals("est")
                    || chave.equals("pe") || chave.equals("cap") || chave.equals("res") || chave.equals("sen")
                    || chave.equals("gen") || chave.equals("fr");
            if (troca != null && (temPonto || (!ambigua && i < palavras.length - 1) || (chave.equals("r") && i == 0 && inicioDeRua))) {
                p = troca;
            } else if (chave.equals("n") && temPonto && i + 1 < palavras.length && palavras[i + 1].toLowerCase(Locale.ROOT).startsWith("s")) {
                p = "Nossa";
            }
            if (sb.length() > 0) sb.append(' ');
            sb.append(p);
        }
        return sb.toString().replace("Nossa S.", "Nossa Senhora").replace("Nossa Sra.", "Nossa Senhora");
    }

    private static String vazioNulo(String s) {
        return s == null || s.isBlank() ? null : s.strip();
    }
}
