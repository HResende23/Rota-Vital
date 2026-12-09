package br.com.rotavital.alocacao.adaptadores.web;

import java.net.URI;
import java.security.Principal;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import jakarta.validation.Valid;
import br.com.rotavital.alocacao.aplicacao.CadastrarRequisicao;
import br.com.rotavital.alocacao.aplicacao.ConfirmarReserva;
import br.com.rotavital.alocacao.aplicacao.ConsultarRequisicoes;
import br.com.rotavital.alocacao.aplicacao.ProporAlocacao;
import br.com.rotavital.alocacao.aplicacao.PropostaAlocacao;
import br.com.rotavital.alocacao.aplicacao.RequisicaoResposta;
import br.com.rotavital.controller.UsuarioDaSessao;

/**
 * Adaptador web da Alocação: traduz HTTP para os casos de uso e confere se a
 * requisição é do usuário logado. As regras ficam no domínio; os erros viram HTTP em
 * {@link TratamentoDeErrosDaAlocacao}.
 */
@RestController
@RequestMapping("/api/v1/requisicoes")
public class AlocacaoController {
    private final CadastrarRequisicao cadastrarRequisicao;
    private final ConsultarRequisicoes consultarRequisicoes;
    private final ProporAlocacao proporAlocacao;
    private final ConfirmarReserva confirmarReserva;
    private final UsuarioDaSessao sessao;

    public AlocacaoController(CadastrarRequisicao cadastrarRequisicao,
                              ConsultarRequisicoes consultarRequisicoes,
                              ProporAlocacao proporAlocacao, ConfirmarReserva confirmarReserva,
                              UsuarioDaSessao sessao) {
        this.cadastrarRequisicao = cadastrarRequisicao;
        this.consultarRequisicoes = consultarRequisicoes;
        this.proporAlocacao = proporAlocacao;
        this.confirmarReserva = confirmarReserva;
        this.sessao = sessao;
    }

    @PostMapping
    public ResponseEntity<RequisicaoResposta> cadastrar(@Valid @RequestBody NovaRequisicaoRequest dados,
                                                        Principal principal) {
        if (!sessao.id(principal).equals(dados.usuarioId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                "O solicitante deve ser o usuário autenticado");
        }
        RequisicaoResposta resposta = cadastrarRequisicao.executar(dados.paraComando());
        return ResponseEntity.created(URI.create("/api/v1/requisicoes/" + resposta.id())).body(resposta);
    }

    @GetMapping("/{id}")
    public RequisicaoResposta consultar(@PathVariable Long id, Principal principal) {
        return doUsuario(id, principal);
    }

    @GetMapping("/{id}/proposta-alocacao")
    public PropostaAlocacao propor(@PathVariable Long id, Principal principal) {
        doUsuario(id, principal);
        return proporAlocacao.executar(id);
    }

    @PostMapping("/{id}/reserva")
    public RequisicaoResposta confirmar(@PathVariable Long id,
                                        @Valid @RequestBody ConfirmacaoReservaRequest dados,
                                        Principal principal) {
        doUsuario(id, principal);
        return confirmarReserva.executar(id, dados.paraComando());
    }

    /** Consulta a requisição (404 se não existir) e exige que ela seja do usuário logado (403). */
    private RequisicaoResposta doUsuario(Long id, Principal principal) {
        RequisicaoResposta requisicao = consultarRequisicoes.porId(id);
        sessao.exigirDono(requisicao, principal);
        return requisicao;
    }
}
