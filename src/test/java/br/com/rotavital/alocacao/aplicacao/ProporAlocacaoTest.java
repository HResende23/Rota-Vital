package br.com.rotavital.alocacao.aplicacao;

import static br.com.rotavital.alocacao.dominio.StatusBolsa.DISPONIVEL;
import static br.com.rotavital.alocacao.dominio.TipoComponente.CONCENTRADO_HEMACIAS;
import static br.com.rotavital.alocacao.dominio.TipoSanguineo.A_POSITIVO;
import static br.com.rotavital.alocacao.dominio.TipoSanguineo.B_POSITIVO;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import br.com.rotavital.alocacao.aplicacao.memoria.CenarioDeAlocacao;
import br.com.rotavital.alocacao.dominio.BolsaHemoComponente;
import br.com.rotavital.alocacao.dominio.RecursoNaoEncontradoException;
import br.com.rotavital.alocacao.dominio.RegraDeNegocioException;
import br.com.rotavital.alocacao.dominio.TipoSanguineo;

class ProporAlocacaoTest {

    private static final LocalDate HOJE = LocalDate.of(2026, 12, 1);
    private final CenarioDeAlocacao mundo = new CenarioDeAlocacao(HOJE);

    @BeforeEach
    void solicitante() {
        mundo.solicitantes.cadastrar(1L);
    }

    private Long requisicao(int quantidade) {
        return mundo.cadastrarRequisicao().executar(new NovaRequisicao(1L, "Hospital Aurora",
            CONCENTRADO_HEMACIAS, A_POSITIVO, quantidade)).id();
    }

    private void bolsa(String codigo, TipoSanguineo tipo, int dias) {
        mundo.bolsas.salvar(new BolsaHemoComponente(codigo, CONCENTRADO_HEMACIAS, tipo,
            HOJE.plusDays(dias), DISPONIVEL));
    }

    @Test
    void propoeAsQueVencemPrimeiroSemReservar() {
        Long id = requisicao(2);
        bolsa("B103", A_POSITIVO, 20);
        bolsa("B101", A_POSITIVO, 5);
        bolsa("B102", A_POSITIVO, 7);
        bolsa("INCOMPATIVEL", B_POSITIVO, 1);

        var proposta = mundo.proporAlocacao().executar(id);

        assertEquals(List.of("B101", "B102"),
            proposta.bolsas().stream().map(BolsaResposta::codigo).toList());
        assertEquals(2, proposta.selecionadas());
        assertEquals(0, proposta.faltantes());
        assertEquals(DISPONIVEL, mundo.bolsas.porCodigo("B101").getStatus());
    }

    @Test
    void informaAsFaltantesQuandoOEstoqueNaoBasta() {
        Long id = requisicao(3);
        bolsa("B1", A_POSITIVO, 1);
        var proposta = mundo.proporAlocacao().executar(id);
        assertEquals(3, proposta.solicitadas());
        assertEquals(1, proposta.selecionadas());
        assertEquals(2, proposta.faltantes());
    }

    @Test
    void requisicaoJaAlocadaNaoTemProposta() {
        Long id = requisicao(1);
        bolsa("B1", A_POSITIVO, 1);
        mundo.confirmarReserva().executar(id, new ConfirmacaoReserva(List.of("B1")));
        var erro = assertThrows(RegraDeNegocioException.class, () -> mundo.proporAlocacao().executar(id));
        assertEquals("Requisição já alocada", erro.getMessage());
    }

    @Test
    void requisicaoInexistente() {
        assertThrows(RecursoNaoEncontradoException.class, () -> mundo.proporAlocacao().executar(99L));
    }
}
