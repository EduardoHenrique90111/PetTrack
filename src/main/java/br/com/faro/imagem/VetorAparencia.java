package br.com.faro.imagem;

/** Vetor de aparência e o nome do modelo que o gerou. Só vetores do mesmo modelo se comparam. */
public record VetorAparencia(String modelo, double[] valores) {}
