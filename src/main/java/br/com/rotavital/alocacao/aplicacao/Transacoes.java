package br.com.rotavital.alocacao.aplicacao;

import java.util.function.Supplier;

/**
 * Porta de transação. O caso de uso diz onde a transação começa e termina; quem a
 * abre de verdade (Spring, JPA) fica na infraestrutura.
 */
public interface Transacoes {

    /** Leitura e escrita: se o trabalho falhar, nada é gravado. */
    <T> T executar(Supplier<T> trabalho);

    /** Só leitura. */
    <T> T consultar(Supplier<T> trabalho);
}
