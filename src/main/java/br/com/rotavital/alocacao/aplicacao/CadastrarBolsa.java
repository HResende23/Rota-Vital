package br.com.rotavital.alocacao.aplicacao;

import java.time.Clock;
import java.time.LocalDate;
import br.com.rotavital.alocacao.dominio.BolsaHemoComponente;
import br.com.rotavital.alocacao.dominio.Bolsas;
import br.com.rotavital.alocacao.dominio.DadoInvalidoException;

/** Caso de uso: registrar uma bolsa no estoque. */
public class CadastrarBolsa {

    private final Bolsas bolsas;
    private final Transacoes transacoes;
    private final Clock relogio;

    public CadastrarBolsa(Bolsas bolsas, Transacoes transacoes, Clock relogio) {
        this.bolsas = bolsas;
        this.transacoes = transacoes;
        this.relogio = relogio;
    }

    public BolsaResposta executar(NovaBolsa dados) {
        return transacoes.executar(() -> {
            LocalDate hoje = LocalDate.now(relogio);
            var bolsa = new BolsaHemoComponente(dados.codigo(), dados.componente(),
                dados.tipoSanguineo(), dados.validade(), dados.status());
            // Regra do cadastro, e não da bolsa: uma bolsa que vence depois de cadastrada
            // continua no estoque e ainda pode ser bloqueada.
            if (bolsa.estaVencidaEm(hoje)) {
                throw new DadoInvalidoException("A validade não pode estar no passado");
            }
            if (bolsas.existe(bolsa.getCodigo())) {
                throw new DadoInvalidoException(
                    "Já existe uma bolsa cadastrada com o código " + bolsa.getCodigo());
            }
            return BolsaResposta.de(bolsas.salvar(bolsa), hoje);
        });
    }
}
