package br.com.rotavital.alocacao.aplicacao;

import java.time.Clock;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import br.com.rotavital.alocacao.dominio.BolsaHemoComponente;
import br.com.rotavital.alocacao.dominio.Bolsas;
import br.com.rotavital.alocacao.dominio.DadoInvalidoException;
import br.com.rotavital.alocacao.dominio.RecursoNaoEncontradoException;
import br.com.rotavital.alocacao.dominio.RegraDeNegocioException;
import br.com.rotavital.alocacao.dominio.Requisicoes;
import br.com.rotavital.alocacao.dominio.ReservaConfirmada;

/**
 * Caso de uso: reservar as bolsas escolhidas para uma requisição. Tudo acontece numa
 * transação só; o monitoramento escuta o evento e abre a remessa nessa mesma
 * transação, então, se a abertura falhar, a reserva inteira é desfeita.
 */
public class ConfirmarReserva {

    private final Requisicoes requisicoes;
    private final Bolsas bolsas;
    private final Transacoes transacoes;
    private final PublicadorDeEventos eventos;
    private final Clock relogio;

    public ConfirmarReserva(Requisicoes requisicoes, Bolsas bolsas, Transacoes transacoes,
                            PublicadorDeEventos eventos, Clock relogio) {
        this.requisicoes = requisicoes;
        this.bolsas = bolsas;
        this.transacoes = transacoes;
        this.eventos = eventos;
        this.relogio = relogio;
    }

    public RequisicaoResposta executar(Long requisicaoId, ConfirmacaoReserva dados) {
        return transacoes.executar(() -> {
            // Bloqueia primeiro a requisição e depois as bolsas, sempre na ordem do código.
            var requisicao = requisicoes.porIdParaReserva(requisicaoId).orElseThrow(
                () -> new RecursoNaoEncontradoException("Requisição não encontrada"));
            if (!requisicao.estaPendente()) {
                throw new RegraDeNegocioException("Requisição já alocada");
            }
            List<String> codigos = dados.codigosBolsas();
            if (codigos.size() != requisicao.getQuantidade()
                    || new HashSet<>(codigos).size() != codigos.size()) {
                throw new DadoInvalidoException("Informe bolsas distintas na quantidade solicitada");
            }
            List<BolsaHemoComponente> selecionadas = bolsas.paraReserva(codigos);
            if (selecionadas.size() != codigos.size()) {
                throw new RecursoNaoEncontradoException("Bolsa não encontrada");
            }
            requisicao.alocar(selecionadas, LocalDate.now(relogio));
            eventos.publicar(new ReservaConfirmada(requisicao.getId()));
            return RequisicaoResposta.de(requisicao);
        });
    }
}
