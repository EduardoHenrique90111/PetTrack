package br.com.faro.seguranca;

import br.com.faro.servico.MuitasTentativas;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LimitePorIpTest {
    @Test
    void bloqueiaDepoisDoLimiteSoParaAqueleIp() {
        LimitePorIp limite = new LimitePorIp(3, Duration.ofHours(1));
        for (int i = 0; i < 3; i++) limite.registrar("10.0.0.1");
        assertThatThrownBy(() -> limite.registrar("10.0.0.1")).isInstanceOf(MuitasTentativas.class);
        assertThatCode(() -> limite.registrar("10.0.0.2")).doesNotThrowAnyException();
    }

    @Test
    void liberaDepoisDaJanelaEZeroDesliga() throws Exception {
        LimitePorIp curto = new LimitePorIp(1, Duration.ofMillis(50));
        curto.registrar("ip");
        Thread.sleep(80);
        assertThatCode(() -> curto.registrar("ip")).doesNotThrowAnyException();

        LimitePorIp desligado = new LimitePorIp(0, Duration.ofHours(1));
        for (int i = 0; i < 100; i++) desligado.registrar("ip");
    }
}
