package br.com.rotavital.alocacao.aplicacao;

import br.com.rotavital.alocacao.dominio.DadoInvalidoException;
import br.com.rotavital.alocacao.dominio.RecursoNaoEncontradoException;
import br.com.rotavital.alocacao.dominio.Requisicao;
import br.com.rotavital.alocacao.dominio.Requisicoes;

/** Caso de uso: um hospital pede bolsas. */
public class CadastrarRequisicao {

    private final Requisicoes requisicoes;
    private final Solicitantes solicitantes;
    private final Transacoes transacoes;

    public CadastrarRequisicao(Requisicoes requisicoes, Solicitantes solicitantes,
                               Transacoes transacoes) {
        this.requisicoes = requisicoes;
        this.solicitantes = solicitantes;
        this.transacoes = transacoes;
    }

    public RequisicaoResposta executar(NovaRequisicao dados) {
        return transacoes.executar(() -> {
            if (dados.usuarioId() == null) {
                throw new DadoInvalidoException("O solicitante é obrigatório");
            }
            if (!solicitantes.existe(dados.usuarioId())) {
                throw new RecursoNaoEncontradoException("Usuário não encontrado");
            }
            var requisicao = new Requisicao(dados.usuarioId(), dados.hospital(),
                dados.componente(), dados.tipoSanguineo(), dados.quantidade());
            return RequisicaoResposta.de(requisicoes.salvar(requisicao));
        });
    }
}
