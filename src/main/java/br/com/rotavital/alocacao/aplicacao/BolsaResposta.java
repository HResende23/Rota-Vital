package br.com.rotavital.alocacao.aplicacao;

import java.time.LocalDate;
import br.com.rotavital.alocacao.dominio.BolsaHemoComponente;
import br.com.rotavital.alocacao.dominio.StatusBolsa;
import br.com.rotavital.alocacao.dominio.TipoComponente;
import br.com.rotavital.alocacao.dominio.TipoSanguineo;

/**
 * Saída com os dados de uma bolsa. "Vencida" e "disponível" já vêm calculadas com a
 * data de hoje, para a tela não precisar conhecer a regra.
 */
public record BolsaResposta(
    String codigo,
    TipoComponente componente,
    TipoSanguineo tipoSanguineo,
    LocalDate validade,
    StatusBolsa status,
    boolean vencida,
    boolean disponivel
) {
    public static BolsaResposta de(BolsaHemoComponente bolsa, LocalDate hoje) {
        return new BolsaResposta(bolsa.getCodigo(), bolsa.getComponente(), bolsa.getTipoSanguineo(),
            bolsa.getValidade(), bolsa.getStatus(), bolsa.estaVencidaEm(hoje),
            bolsa.estaDisponivelEm(hoje));
    }
}
