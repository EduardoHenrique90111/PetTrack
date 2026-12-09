package br.com.faro.seguranca;

import br.com.faro.servico.MuitasTentativas;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Limita quantos códigos de acesso um mesmo endereço IP pode pedir por hora. Sem isso, alguém
 * poderia usar o PetTrack para mandar e-mails para milhares de endereços e a conta do Gmail
 * seria bloqueada por spam. Use 0 em {@code pettrack.auth.codigos-por-ip-hora} para desligar.
 */
@Component
public class LimitePorIp {
    private static final int MAX_IPS = 10_000;

    private final int maximo;
    private final long janelaMs;
    private final Map<String, Deque<Long>> pedidos = new LinkedHashMap<>(256, .75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Deque<Long>> e) {
            return size() > MAX_IPS;
        }
    };

    @Autowired
    public LimitePorIp(@Value("${pettrack.auth.codigos-por-ip-hora:30}") int maximo) {
        this(maximo, Duration.ofHours(1));
    }

    LimitePorIp(int maximo, Duration janela) {
        this.maximo = maximo;
        this.janelaMs = janela.toMillis();
    }

    public synchronized void registrar(String ip) {
        if (maximo <= 0 || ip == null) return;
        long agora = System.currentTimeMillis();
        Deque<Long> fila = pedidos.computeIfAbsent(ip, k -> new ArrayDeque<>());
        for (Iterator<Long> it = fila.iterator(); it.hasNext(); ) {
            if (it.next() < agora - janelaMs) it.remove();
            else break;
        }
        if (fila.size() >= maximo) {
            throw new MuitasTentativas("Muitos pedidos de código a partir desta rede. Tente de novo mais tarde.");
        }
        fila.addLast(agora);
    }
}
