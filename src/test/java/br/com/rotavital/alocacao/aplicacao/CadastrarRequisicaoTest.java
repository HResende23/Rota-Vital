package br.com.rotavital.alocacao.aplicacao;

import static br.com.rotavital.alocacao.dominio.TipoComponente.CONCENTRADO_HEMACIAS;
import static br.com.rotavital.alocacao.dominio.TipoSanguineo.A_POSITIVO;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import br.com.rotavital.alocacao.aplicacao.memoria.CenarioDeAlocacao;
import br.com.rotavital.alocacao.dominio.DadoInvalidoException;
import br.com.rotavital.alocacao.dominio.RecursoNaoEncontradoException;
import br.com.rotavital.alocacao.dominio.StatusRequisicao;

class CadastrarRequisicaoTest {

    private final CenarioDeAlocacao mundo = new CenarioDeAlocacao(LocalDate.of(2026, 12, 1));

    @Test
    void cadastraRequisicaoPendenteDoSolicitante() {
        mundo.solicitantes.cadastrar(7L);
        var resposta = mundo.cadastrarRequisicao().executar(
            new NovaRequisicao(7L, "Hospital Aurora", CONCENTRADO_HEMACIAS, A_POSITIVO, 2));
        assertEquals(StatusRequisicao.PENDENTE_ALOCACAO, resposta.status());
        assertEquals(7L, resposta.usuarioId());
        assertTrue(resposta.codigosBolsas().isEmpty());
        assertEquals(1, mundo.requisicoes.quantidade());
    }

    @Test
    void solicitanteInexistenteNaoGravaNada() {
        var erro = assertThrows(RecursoNaoEncontradoException.class, () -> mundo.cadastrarRequisicao()
            .executar(new NovaRequisicao(99L, "Hospital Aurora", CONCENTRADO_HEMACIAS, A_POSITIVO, 1)));
        assertEquals("Usuário não encontrado", erro.getMessage());
        assertEquals(0, mundo.requisicoes.quantidade());
    }

    @Test
    void dadosInvalidosSaoRecusadosPeloDominio() {
        mundo.solicitantes.cadastrar(7L);
        assertThrows(DadoInvalidoException.class, () -> mundo.cadastrarRequisicao()
            .executar(new NovaRequisicao(7L, "Hospital Aurora", CONCENTRADO_HEMACIAS, A_POSITIVO, 0)));
        assertThrows(DadoInvalidoException.class, () -> mundo.cadastrarRequisicao()
            .executar(new NovaRequisicao(null, "Hospital Aurora", CONCENTRADO_HEMACIAS, A_POSITIVO, 1)));
        assertEquals(0, mundo.requisicoes.quantidade());
    }
}
