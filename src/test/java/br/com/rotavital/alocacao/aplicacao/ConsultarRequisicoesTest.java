package br.com.rotavital.alocacao.aplicacao;

import static br.com.rotavital.alocacao.dominio.TipoComponente.PLASMA;
import static br.com.rotavital.alocacao.dominio.TipoSanguineo.O_NEGATIVO;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import br.com.rotavital.alocacao.aplicacao.memoria.CenarioDeAlocacao;
import br.com.rotavital.alocacao.dominio.RecursoNaoEncontradoException;

class ConsultarRequisicoesTest {

    private final CenarioDeAlocacao mundo = new CenarioDeAlocacao(LocalDate.of(2026, 12, 1));

    @Test
    void listaAsRequisicoesDoSolicitanteDaMaisRecenteParaAMaisAntiga() {
        mundo.solicitantes.cadastrar(1L);
        mundo.solicitantes.cadastrar(2L);
        var cadastrar = mundo.cadastrarRequisicao();
        var primeira = cadastrar.executar(new NovaRequisicao(1L, "Hospital A", PLASMA, O_NEGATIVO, 1));
        cadastrar.executar(new NovaRequisicao(2L, "Hospital B", PLASMA, O_NEGATIVO, 1));
        var terceira = cadastrar.executar(new NovaRequisicao(1L, "Hospital C", PLASMA, O_NEGATIVO, 1));

        var doSolicitante = mundo.consultarRequisicoes().doSolicitante(1L);

        assertEquals(2, doSolicitante.size());
        assertEquals(terceira.id(), doSolicitante.get(0).id());
        assertEquals(primeira.id(), doSolicitante.get(1).id());
    }

    @Test
    void requisicaoInexistenteEhRecursoNaoEncontrado() {
        var erro = assertThrows(RecursoNaoEncontradoException.class,
            () -> mundo.consultarRequisicoes().porId(42L));
        assertEquals("Requisição não encontrada", erro.getMessage());
    }
}
