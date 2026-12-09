package br.com.faro.seguranca;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CifraEmailTest {
    private static byte[] chave(int semente) {
        byte[] k = new byte[32];
        Arrays.fill(k, (byte) semente);
        return k;
    }

    @Test
    void cifraEDecifra() {
        CifraEmail c = new CifraEmail(chave(1));
        String cifrado = c.cifrar("ana@exemplo.com");
        assertThat(cifrado).startsWith("v1:").doesNotContain("ana").doesNotContain("@");
        assertThat(c.decifrar(cifrado)).isEqualTo("ana@exemplo.com");
    }

    @Test
    void mesmoEmailGeraCifrasDiferentesMasMesmoIndice() {
        CifraEmail c = new CifraEmail(chave(1));
        assertThat(c.cifrar("ana@exemplo.com")).isNotEqualTo(c.cifrar("ana@exemplo.com"));
        assertThat(c.indice("ana@exemplo.com")).isEqualTo(c.indice("  ANA@Exemplo.com ")).hasSize(64);
        assertThat(c.indice("ana@exemplo.com")).isNotEqualTo(c.indice("bia@exemplo.com"));
    }

    @Test
    void indiceDependeDaChave() {
        assertThat(new CifraEmail(chave(1)).indice("ana@exemplo.com"))
                .isNotEqualTo(new CifraEmail(chave(2)).indice("ana@exemplo.com"));
    }

    @Test
    void chaveErradaNaoAbreEAvisa() {
        String cifrado = new CifraEmail(chave(1)).cifrar("ana@exemplo.com");
        CifraEmail outra = new CifraEmail(chave(2));
        assertThatThrownBy(() -> outra.decifrar(cifrado)).isInstanceOf(CifraEmail.ChaveErrada.class);
    }

    @Test
    void textoAntigoSemCifraPassaDireto() {
        CifraEmail c = new CifraEmail(chave(1));
        assertThat(c.decifrar("velho@exemplo.com")).isEqualTo("velho@exemplo.com");
        assertThat(c.cifrar(null)).isNull();
    }

    @Test
    void mascaraParaLog() {
        assertThat(CifraEmail.mascarar("joaquim@gmail.com")).isEqualTo("jo***@gmail.com");
        assertThat(CifraEmail.mascarar("a@b.com")).isEqualTo("a***@b.com");
        assertThat(CifraEmail.mascarar("v1:abc")).isEqualTo("(cifrado)");
    }

    @Test
    void criaArquivoDeChaveUmaVezEReusa(@TempDir Path pasta) throws Exception {
        Path arquivo = pasta.resolve("config/chave-dados.txt");
        byte[] primeira = CifraEmail.carregarChave("", arquivo);
        assertThat(Files.exists(arquivo)).isTrue();
        assertThat(CifraEmail.carregarChave("", arquivo)).isEqualTo(primeira).hasSize(32);
    }

    @Test
    void recusaChaveCurta() {
        assertThatThrownBy(() -> CifraEmail.carregarChave("YWJj", Path.of("nao-usado.txt")))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("32 bytes");
    }
}
