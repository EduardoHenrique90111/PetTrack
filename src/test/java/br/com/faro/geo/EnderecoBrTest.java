package br.com.faro.geo;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class EnderecoBrTest {

    @Test
    void separaEnderecoCompletoNoFormatoDosCorreios() {
        var c = EnderecoBr.interpretar("Rua Victor Barreto, 2288 - Centro, Canoas - RS, 92010-000");
        assertThat(c.rua()).isEqualTo("Rua Victor Barreto");
        assertThat(c.numero()).isEqualTo("2288");
        assertThat(c.bairro()).isEqualTo("Centro");
        assertThat(c.cidade()).isEqualTo("Canoas");
        assertThat(c.uf()).isEqualTo("RS");
        assertThat(c.estado()).isEqualTo("Rio Grande do Sul");
        assertThat(c.cep()).isEqualTo("92010000");
        assertThat(c.ruaComNumero(true)).isEqualTo("2288 Rua Victor Barreto");
        assertThat(c.variantes()).first().isEqualTo("Rua Victor Barreto 2288, Canoas, Rio Grande do Sul");
    }

    @Test
    void expandeAbreviacoesEEntendeCidadeBarraUf() {
        var c = EnderecoBr.interpretar("av. Getúlio Vargas 1500, canoas/rs");
        assertThat(c.rua()).isEqualTo("Avenida Getúlio Vargas");
        assertThat(c.numero()).isEqualTo("1500");
        assertThat(c.cidade()).isEqualTo("canoas");
        assertThat(c.uf()).isEqualTo("RS");
    }

    @Test
    void ignoraComplementoENumeroComSimbolo() {
        var c = EnderecoBr.interpretar("R. Gal. Osório, nº 45, apto 302, Niterói RJ");
        assertThat(c.rua()).isEqualTo("Rua General Osório");
        assertThat(c.numero()).isEqualTo("45");
        assertThat(c.cidade()).isEqualTo("Niterói");
        assertThat(c.uf()).isEqualTo("RJ");
        assertThat(c.bairro()).isNull();
    }

    @Test
    void enderecoSemVirgulas() {
        var c = EnderecoBr.interpretar("Av Paulista 1000 São Paulo");
        assertThat(c.rua()).isEqualTo("Avenida Paulista");
        assertThat(c.numero()).isEqualTo("1000");
        assertThat(c.cidade()).isEqualTo("São Paulo");
    }

    @Test
    void numeroQueFazParteDoNomeDaRua() {
        assertThat(EnderecoBr.interpretar("Rua 7 de Setembro").rua()).isEqualTo("Rua 7 de Setembro");
        assertThat(EnderecoBr.interpretar("Rua 7 de Setembro").numero()).isNull();
        var c = EnderecoBr.interpretar("rua xv de novembro, 50, curitiba pr");
        assertThat(c.rua()).isEqualTo("rua xv de novembro");
        assertThat(c.numero()).isEqualTo("50");
        assertThat(c.cidade()).isEqualTo("curitiba");
        assertThat(c.uf()).isEqualTo("PR");
    }

    @Test
    void soCep() {
        var c = EnderecoBr.interpretar("92010-000");
        assertThat(c.cep()).isEqualTo("92010000");
        assertThat(c.soCep()).isTrue();
        var completa = c.completar("Rua Victor Barreto", "Centro", "Canoas", "RS");
        assertThat(completa.rua()).isEqualTo("Rua Victor Barreto");
        assertThat(completa.cidade()).isEqualTo("Canoas");
        assertThat(completa.soCep()).isFalse();
    }

    @Test
    void bairroECidade() {
        var c = EnderecoBr.interpretar("Moinhos de Vento, Porto Alegre");
        assertThat(c.rua()).isNull();
        assertThat(c.bairro()).isEqualTo("Moinhos de Vento");
        assertThat(c.cidade()).isEqualTo("Porto Alegre");
        assertThat(c.variantes()).contains("Moinhos de Vento, Porto Alegre", "Porto Alegre");
    }

    @Test
    void nomeDeLugarSozinho() {
        var c = EnderecoBr.interpretar("Unilasalle");
        assertThat(c.nome()).isEqualTo("Unilasalle");
        assertThat(c.variantes()).containsExactly("Unilasalle");
    }

    @Test
    void siglaDoEstadoPorNomeOuCodigo() {
        assertThat(EnderecoBr.siglaDoEstado("BR-RS")).isEqualTo("RS");
        assertThat(EnderecoBr.siglaDoEstado("Sao Paulo")).isEqualTo("SP");
        assertThat(EnderecoBr.siglaDoEstado("Paraná")).isEqualTo("PR");
        assertThat(EnderecoBr.siglaDoEstado("Narnia")).isNull();
    }
}
