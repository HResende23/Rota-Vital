package br.com.rotavital.alocacao.aplicacao.memoria;

import java.util.function.Supplier;
import br.com.rotavital.alocacao.aplicacao.Transacoes;

/** Sem banco não há transação: o trabalho roda direto. */
public class TransacoesDiretas implements Transacoes {

    @Override
    public <T> T executar(Supplier<T> trabalho) {
        return trabalho.get();
    }

    @Override
    public <T> T consultar(Supplier<T> trabalho) {
        return trabalho.get();
    }
}
