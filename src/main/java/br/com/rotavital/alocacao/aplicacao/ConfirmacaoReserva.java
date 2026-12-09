package br.com.rotavital.alocacao.aplicacao;

import java.util.List;

/** Entrada do caso de uso ConfirmarReserva: os códigos das bolsas escolhidas. */
public record ConfirmacaoReserva(List<String> codigosBolsas) {

    public ConfirmacaoReserva {
        codigosBolsas = codigosBolsas == null ? List.of() : List.copyOf(codigosBolsas);
    }
}
