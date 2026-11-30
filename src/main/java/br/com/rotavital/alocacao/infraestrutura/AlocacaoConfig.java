package br.com.rotavital.alocacao.infraestrutura;

import java.time.Clock;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;
import br.com.rotavital.alocacao.aplicacao.CadastrarBolsa;
import br.com.rotavital.alocacao.aplicacao.CadastrarRequisicao;
import br.com.rotavital.alocacao.aplicacao.ConfirmarReserva;
import br.com.rotavital.alocacao.aplicacao.ConsultarEstoque;
import br.com.rotavital.alocacao.aplicacao.ConsultarRequisicoes;
import br.com.rotavital.alocacao.aplicacao.ProporAlocacao;
import br.com.rotavital.alocacao.aplicacao.PublicadorDeEventos;
import br.com.rotavital.alocacao.aplicacao.Solicitantes;
import br.com.rotavital.alocacao.aplicacao.Transacoes;
import br.com.rotavital.alocacao.dominio.Bolsas;
import br.com.rotavital.alocacao.dominio.Requisicoes;

/**
 * Monta a Alocação: é aqui, e só aqui, que os casos de uso encontram o Spring.
 * As classes da aplicação não têm nenhuma anotação do framework.
 */
@Configuration
public class AlocacaoConfig {

    @Bean
    Transacoes transacoes(PlatformTransactionManager gerenciador) {
        return new TransacoesSpring(gerenciador);
    }

    @Bean
    PublicadorDeEventos publicadorDeEventos(ApplicationEventPublisher publicador) {
        return new PublicadorDeEventosSpring(publicador);
    }

    @Bean
    CadastrarRequisicao cadastrarRequisicao(Requisicoes requisicoes, Solicitantes solicitantes,
                                            Transacoes transacoes) {
        return new CadastrarRequisicao(requisicoes, solicitantes, transacoes);
    }

    @Bean
    ConsultarRequisicoes consultarRequisicoes(Requisicoes requisicoes, Transacoes transacoes) {
        return new ConsultarRequisicoes(requisicoes, transacoes);
    }

    @Bean
    ProporAlocacao proporAlocacao(Requisicoes requisicoes, Bolsas bolsas, Transacoes transacoes,
                                  Clock relogio) {
        return new ProporAlocacao(requisicoes, bolsas, transacoes, relogio);
    }

    @Bean
    ConfirmarReserva confirmarReserva(Requisicoes requisicoes, Bolsas bolsas,
                                      Transacoes transacoes, PublicadorDeEventos eventos,
                                      Clock relogio) {
        return new ConfirmarReserva(requisicoes, bolsas, transacoes, eventos, relogio);
    }

    @Bean
    CadastrarBolsa cadastrarBolsa(Bolsas bolsas, Transacoes transacoes, Clock relogio) {
        return new CadastrarBolsa(bolsas, transacoes, relogio);
    }

    @Bean
    ConsultarEstoque consultarEstoque(Bolsas bolsas, Transacoes transacoes, Clock relogio) {
        return new ConsultarEstoque(bolsas, transacoes, relogio);
    }
}
