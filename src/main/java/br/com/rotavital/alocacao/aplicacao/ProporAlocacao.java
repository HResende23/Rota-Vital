package br.com.rotavital.alocacao.aplicacao;

import java.time.Clock;
import java.time.LocalDate;
import br.com.rotavital.alocacao.dominio.Bolsas;
import br.com.rotavital.alocacao.dominio.RecursoNaoEncontradoException;
import br.com.rotavital.alocacao.dominio.RegraDeNegocioException;
import br.com.rotavital.alocacao.dominio.Requisicoes;
import br.com.rotavital.alocacao.dominio.SelecaoFefo;

/** Caso de uso: sugerir bolsas para uma requisição pendente, sem reservar nada. */
public class ProporAlocacao {

    private final Requisicoes requisicoes;
    private final Bolsas bolsas;
    private final Transacoes transacoes;
    private final Clock relogio;
    private final SelecaoFefo fefo = new SelecaoFefo();

    public ProporAlocacao(Requisicoes requisicoes, Bolsas bolsas, Transacoes transacoes,
                          Clock relogio) {
        this.requisicoes = requisicoes;
        this.bolsas = bolsas;
        this.transacoes = transacoes;
        this.relogio = relogio;
    }

    public PropostaAlocacao executar(Long requisicaoId) {
        return transacoes.consultar(() -> {
            var requisicao = requisicoes.porId(requisicaoId).orElseThrow(
                () -> new RecursoNaoEncontradoException("Requisição não encontrada"));
            if (!requisicao.estaPendente()) {
                throw new RegraDeNegocioException("Requisição já alocada");
            }
            LocalDate hoje = LocalDate.now(relogio);
            var selecionadas = fefo.selecionar(requisicao,
                bolsas.candidatasPara(requisicao.getComponente(), hoje), hoje);
            return new PropostaAlocacao(requisicaoId, requisicao.getQuantidade(),
                selecionadas.size(), requisicao.getQuantidade() - selecionadas.size(),
                selecionadas.stream().map(bolsa -> BolsaResposta.de(bolsa, hoje)).toList());
        });
    }
}
