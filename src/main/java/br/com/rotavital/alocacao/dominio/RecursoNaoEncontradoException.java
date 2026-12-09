package br.com.rotavital.alocacao.dominio;

/** Requisição, bolsa ou solicitante que não existe. A API responde 404. */
public class RecursoNaoEncontradoException extends RuntimeException {

    public RecursoNaoEncontradoException(String mensagem) {
        super(mensagem);
    }
}
