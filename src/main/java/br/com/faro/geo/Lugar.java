package br.com.faro.geo;

import java.util.List;

/**
 * Um lugar encontrado na busca de endereço.
 *
 * @param caixa    área do lugar como [sul, oeste, norte, leste], ou nulo para um ponto
 * @param precisao "numero" (casa), "rua", "bairro", "cidade" ou "lugar" (comércio, praça, escola…)
 */
public record Lugar(String titulo, String detalhe, double latitude, double longitude, List<Double> caixa,
                    String precisao) {
}
