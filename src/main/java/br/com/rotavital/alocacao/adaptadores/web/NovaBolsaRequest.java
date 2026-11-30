package br.com.rotavital.alocacao.adaptadores.web;

import java.time.LocalDate;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import br.com.rotavital.alocacao.aplicacao.NovaBolsa;
import br.com.rotavital.alocacao.dominio.StatusBolsa;
import br.com.rotavital.alocacao.dominio.TipoComponente;
import br.com.rotavital.alocacao.dominio.TipoSanguineo;

/**
 * Corpo JSON de POST /api/v1/bolsas, com os mesmos campos de antes. As anotações que
 * ficavam na entidade moram aqui agora. "Não aceitar bolsa vencida" é regra do caso de
 * uso CadastrarBolsa, que usa o relógio da aplicação.
 */
public record NovaBolsaRequest(
    @NotBlank(message = "O código da bolsa é obrigatório") String codigo,
    @NotNull(message = "O tipo de componente é obrigatório") TipoComponente componente,
    @NotNull(message = "O tipo sanguíneo é obrigatório") TipoSanguineo tipoSanguineo,
    @NotNull(message = "A validade é obrigatória") LocalDate validade,
    @NotNull(message = "O status da bolsa é obrigatório") StatusBolsa status
) {
    public NovaBolsa paraComando() {
        return new NovaBolsa(codigo, componente, tipoSanguineo, validade, status);
    }
}
