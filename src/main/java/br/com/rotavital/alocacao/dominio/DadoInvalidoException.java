package br.com.rotavital.alocacao.dominio;

/** Dado que não respeita uma invariante do domínio. A API responde 400. */
public class DadoInvalidoException extends IllegalArgumentException {

    public DadoInvalidoException(String mensagem) {
        super(mensagem);
    }
}
