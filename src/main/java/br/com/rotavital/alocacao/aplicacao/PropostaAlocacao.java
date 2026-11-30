package br.com.rotavital.alocacao.aplicacao;

import java.util.List;

/** Saída do caso de uso ProporAlocacao. */
public record PropostaAlocacao(
    Long requisicaoId,
    int solicitadas,
    int selecionadas,
    int faltantes,
    List<BolsaResposta> bolsas
) {}
