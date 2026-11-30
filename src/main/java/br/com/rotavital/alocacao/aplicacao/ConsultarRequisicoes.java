package br.com.rotavital.alocacao.aplicacao;

import java.util.List;
import br.com.rotavital.alocacao.dominio.RecursoNaoEncontradoException;
import br.com.rotavital.alocacao.dominio.Requisicoes;

/** Caso de uso: consultar uma requisição ou as requisições de um solicitante. */
public class ConsultarRequisicoes {

    private final Requisicoes requisicoes;
    private final Transacoes transacoes;

    public ConsultarRequisicoes(Requisicoes requisicoes, Transacoes transacoes) {
        this.requisicoes = requisicoes;
        this.transacoes = transacoes;
    }

    public RequisicaoResposta porId(Long id) {
        return transacoes.consultar(() -> requisicoes.porId(id)
            .map(RequisicaoResposta::de)
            .orElseThrow(() -> new RecursoNaoEncontradoException("Requisição não encontrada")));
    }

    public List<RequisicaoResposta> doSolicitante(Long usuarioId) {
        return transacoes.consultar(() -> requisicoes.doSolicitante(usuarioId).stream()
            .map(RequisicaoResposta::de)
            .toList());
    }
}
