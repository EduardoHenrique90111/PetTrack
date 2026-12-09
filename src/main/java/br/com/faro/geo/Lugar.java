package br.com.faro.geo;

import java.util.List;

public record Lugar(String titulo, String detalhe, double latitude, double longitude, List<Double> caixa,
                    String precisao) {
}
