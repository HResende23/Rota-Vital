package br.com.rotavital.alocacao.aplicacao;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import br.com.rotavital.alocacao.dominio.Bolsas;

/** Caso de uso: listar o estoque com a situação de cada bolsa na data de hoje. */
public class ConsultarEstoque {

    private final Bolsas bolsas;
    private final Transacoes transacoes;
    private final Clock relogio;

    public ConsultarEstoque(Bolsas bolsas, Transacoes transacoes, Clock relogio) {
        this.bolsas = bolsas;
        this.transacoes = transacoes;
        this.relogio = relogio;
    }

    public List<BolsaResposta> executar() {
        return transacoes.consultar(() -> {
            LocalDate hoje = LocalDate.now(relogio);
            return bolsas.todas().stream().map(bolsa -> BolsaResposta.de(bolsa, hoje)).toList();
        });
    }
}
