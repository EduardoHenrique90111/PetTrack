package br.com.faro.web;

import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.boot.autoconfigure.flyway.FlywayMigrationStrategy;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.test.context.TestPropertySource;

/**
 * US01: o mesmo fluxo de ponta a ponta, num PostgreSQL de verdade (esquema criado pelo Flyway).
 * Rode com: FARO_TESTE_POSTGRES=jdbc:postgresql://localhost:5432/faro_teste mvn test
 * (usuário e senha "faro", como no docker-compose.yml).
 */
@EnabledIfEnvironmentVariable(named = "FARO_TESTE_POSTGRES", matches = "jdbc:postgresql:.+")
@TestPropertySource(properties = {
        "spring.datasource.url=${FARO_TESTE_POSTGRES}",
        "spring.datasource.username=faro",
        "spring.datasource.password=faro",
        "spring.flyway.clean-disabled=false"
})
class FluxoRelatoPostgresTest extends FluxoRelatoTest {

    /** Começa sempre de um banco vazio, para o teste poder rodar várias vezes. */
    @TestConfiguration
    static class BancoLimpo {
        @Bean
        FlywayMigrationStrategy limparEMigrar() {
            return flyway -> {
                flyway.clean();
                flyway.migrate();
            };
        }
    }
}
