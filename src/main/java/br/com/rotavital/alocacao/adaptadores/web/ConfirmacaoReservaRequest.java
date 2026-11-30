package br.com.rotavital.alocacao.adaptadores.web;

import java.util.List;
import jakarta.validation.constraints.*;
import br.com.rotavital.alocacao.aplicacao.ConfirmacaoReserva;

/** Corpo JSON de POST /api/v1/requisicoes/{id}/reserva. */
public record ConfirmacaoReservaRequest(
    @NotEmpty @Size(max = 1000) List<@NotBlank String> codigosBolsas
) {
    public ConfirmacaoReserva paraComando() {
        return new ConfirmacaoReserva(codigosBolsas);
    }
}
