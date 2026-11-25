package br.com.faro.servico;

import br.com.faro.dominio.Especie;
import br.com.faro.dominio.Porte;
import br.com.faro.dominio.Situacao;
import br.com.faro.dominio.TipoRelato;

import java.time.Instant;

/** Dados de um relato novo, já validados pela camada web. */
public record NovoRelato(
        TipoRelato tipo,
        Especie especie,
        Porte porte,
        Situacao situacao,
        String nomePet,
        String descricao,
        String contato,
        double latitude,
        double longitude,
        Double raioKm,
        Instant vistoEm,
        byte[] foto) {}
