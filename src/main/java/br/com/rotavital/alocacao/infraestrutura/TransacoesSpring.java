package br.com.rotavital.alocacao.infraestrutura;

import java.util.function.Supplier;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import br.com.rotavital.alocacao.aplicacao.Transacoes;

/** Implementa a porta de transação com o gerenciador de transações do Spring. */
public class TransacoesSpring implements Transacoes {

    private final TransactionTemplate escrita;
    private final TransactionTemplate leitura;

    public TransacoesSpring(PlatformTransactionManager gerenciador) {
        this.escrita = new TransactionTemplate(gerenciador);
        this.leitura = new TransactionTemplate(gerenciador);
        this.leitura.setReadOnly(true);
    }

    @Override
    public <T> T executar(Supplier<T> trabalho) {
        return escrita.execute(status -> trabalho.get());
    }

    @Override
    public <T> T consultar(Supplier<T> trabalho) {
        return leitura.execute(status -> trabalho.get());
    }
}
