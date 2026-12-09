package br.com.rotavital.alocacao.adaptadores.web;

import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;
import br.com.rotavital.alocacao.dominio.DadoInvalidoException;
import br.com.rotavital.alocacao.dominio.RecursoNaoEncontradoException;
import br.com.rotavital.alocacao.dominio.RegraDeNegocioException;

/**
 * Traduz as exceções do domínio para HTTP, sempre com o corpo {"erro": "..."}.
 * O domínio só diz o que deu errado; o código HTTP é decisão deste adaptador.
 */
@RestControllerAdvice(assignableTypes = {AlocacaoController.class, EstoqueController.class})
public class TratamentoDeErrosDaAlocacao {

    @ExceptionHandler(DadoInvalidoException.class)
    public ResponseEntity<Map<String, String>> dadoInvalido(DadoInvalidoException erro) {
        return corpo(HttpStatus.BAD_REQUEST, erro.getMessage());
    }

    @ExceptionHandler(RecursoNaoEncontradoException.class)
    public ResponseEntity<Map<String, String>> naoEncontrado(RecursoNaoEncontradoException erro) {
        return corpo(HttpStatus.NOT_FOUND, erro.getMessage());
    }

    @ExceptionHandler(RegraDeNegocioException.class)
    public ResponseEntity<Map<String, String>> regraDeNegocio(RegraDeNegocioException erro) {
        return corpo(HttpStatus.CONFLICT, erro.getMessage());
    }

    /** Erros do próprio adaptador, como o 403 de quem acessa a requisição de outro usuário. */
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, String>> statusHttp(ResponseStatusException erro) {
        return corpo(erro.getStatusCode(), erro.getReason());
    }

    private static ResponseEntity<Map<String, String>> corpo(HttpStatusCode status, String mensagem) {
        return ResponseEntity.status(status).body(Map.of("erro", mensagem != null ? mensagem : "Erro " + status.value()));
    }
}
