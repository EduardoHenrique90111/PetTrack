package br.com.faro;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class FaroApplicationTest {
    @Test
    void converteEnderecoDoNeonParaJdbc() {
        var j = FaroApplication.converter(
                "postgresql://neondb_owner:s3nh%40x@ep-azul-123.sa-east-1.aws.neon.tech/neondb?sslmode=require&channel_binding=require");
        assertThat(j.url()).isEqualTo("jdbc:postgresql://ep-azul-123.sa-east-1.aws.neon.tech/neondb?sslmode=require&channelBinding=require");
        assertThat(j.usuario()).isEqualTo("neondb_owner");
        assertThat(j.senha()).isEqualTo("s3nh@x");
    }

    @Test
    void colocaSslQuandoFalta() {
        var j = FaroApplication.converter("postgres://u:p@host:5433/faro");
        assertThat(j.url()).isEqualTo("jdbc:postgresql://host:5433/faro?sslmode=require");
    }
}
