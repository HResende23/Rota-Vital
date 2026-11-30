package br.com.rotavital.alocacao.aplicacao.memoria;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import br.com.rotavital.alocacao.aplicacao.CadastrarBolsa;
import br.com.rotavital.alocacao.aplicacao.CadastrarRequisicao;
import br.com.rotavital.alocacao.aplicacao.ConfirmarReserva;
import br.com.rotavital.alocacao.aplicacao.ConsultarEstoque;
import br.com.rotavital.alocacao.aplicacao.ConsultarRequisicoes;
import br.com.rotavital.alocacao.aplicacao.ProporAlocacao;

/**
 * Monta os casos de uso com adaptadores em memória e um relógio fixo. É o "mundo"
 * dos testes da aplicação e dos cenários BDD: nada de Spring, nada de banco.
 */
public class CenarioDeAlocacao {

    public static final ZoneId FUSO = ZoneId.of("America/Fortaleza");

    public final RequisicoesEmMemoria requisicoes = new RequisicoesEmMemoria();
    public final BolsasEmMemoria bolsas = new BolsasEmMemoria();
    public final SolicitantesEmMemoria solicitantes = new SolicitantesEmMemoria();
    public final EventosRegistrados eventos = new EventosRegistrados();
    private final TransacoesDiretas transacoes = new TransacoesDiretas();
    private Clock relogio;

    public CenarioDeAlocacao(LocalDate hoje) {
        hojeE(hoje);
    }

    public final void hojeE(LocalDate hoje) {
        this.relogio = Clock.fixed(hoje.atTime(9, 0).atZone(FUSO).toInstant(), FUSO);
    }

    public LocalDate hoje() {
        return LocalDate.now(relogio);
    }

    public CadastrarRequisicao cadastrarRequisicao() {
        return new CadastrarRequisicao(requisicoes, solicitantes, transacoes);
    }

    public ConsultarRequisicoes consultarRequisicoes() {
        return new ConsultarRequisicoes(requisicoes, transacoes);
    }

    public ProporAlocacao proporAlocacao() {
        return new ProporAlocacao(requisicoes, bolsas, transacoes, relogio);
    }

    public ConfirmarReserva confirmarReserva() {
        return new ConfirmarReserva(requisicoes, bolsas, transacoes, eventos, relogio);
    }

    public CadastrarBolsa cadastrarBolsa() {
        return new CadastrarBolsa(bolsas, transacoes, relogio);
    }

    public ConsultarEstoque consultarEstoque() {
        return new ConsultarEstoque(bolsas, transacoes, relogio);
    }
}
