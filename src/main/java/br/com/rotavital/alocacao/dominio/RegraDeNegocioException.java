package br.com.rotavital.alocacao.dominio;

/** Operação que a situação atual do domínio não permite. A API responde 409. */
public class RegraDeNegocioException extends IllegalStateException {

    public RegraDeNegocioException(String mensagem) {
        super(mensagem);
    }
}
