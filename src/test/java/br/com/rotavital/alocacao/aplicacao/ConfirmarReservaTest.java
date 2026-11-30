package br.com.rotavital.alocacao.aplicacao;

import static br.com.rotavital.alocacao.dominio.StatusBolsa.DISPONIVEL;
import static br.com.rotavital.alocacao.dominio.StatusBolsa.RESERVADA;
import static br.com.rotavital.alocacao.dominio.TipoComponente.CONCENTRADO_HEMACIAS;
import static br.com.rotavital.alocacao.dominio.TipoSanguineo.A_POSITIVO;
import static br.com.rotavital.alocacao.dominio.TipoSanguineo.B_POSITIVO;
import static br.com.rotavital.alocacao.dominio.TipoSanguineo.O_NEGATIVO;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import br.com.rotavital.alocacao.aplicacao.memoria.CenarioDeAlocacao;
import br.com.rotavital.alocacao.dominio.BolsaHemoComponente;
import br.com.rotavital.alocacao.dominio.DadoInvalidoException;
import br.com.rotavital.alocacao.dominio.RecursoNaoEncontradoException;
import br.com.rotavital.alocacao.dominio.RegraDeNegocioException;
import br.com.rotavital.alocacao.dominio.ReservaConfirmada;
import br.com.rotavital.alocacao.dominio.StatusRequisicao;
import br.com.rotavital.alocacao.dominio.TipoSanguineo;

class ConfirmarReservaTest {

    private static final LocalDate HOJE = LocalDate.of(2026, 12, 1);
    private final CenarioDeAlocacao mundo = new CenarioDeAlocacao(HOJE);
    private Long id;

    @BeforeEach
    void requisicaoDeDuasBolsas() {
        mundo.solicitantes.cadastrar(1L);
        id = mundo.cadastrarRequisicao().executar(new NovaRequisicao(1L, "Hospital Aurora",
            CONCENTRADO_HEMACIAS, A_POSITIVO, 2)).id();
        bolsa("B101", O_NEGATIVO, 5);
        bolsa("B102", A_POSITIVO, 7);
        bolsa("B103", B_POSITIVO, 7);
        bolsa("VENCIDA", A_POSITIVO, -1);
    }

    private void bolsa(String codigo, TipoSanguineo tipo, int dias) {
        mundo.bolsas.salvar(new BolsaHemoComponente(codigo, CONCENTRADO_HEMACIAS, tipo,
            HOJE.plusDays(dias), DISPONIVEL));
    }

    private RequisicaoResposta reservar(String... codigos) {
        return mundo.confirmarReserva().executar(id, new ConfirmacaoReserva(List.of(codigos)));
    }

    private void nadaMudou(String... codigos) {
        assertEquals(StatusRequisicao.PENDENTE_ALOCACAO, mundo.consultarRequisicoes().porId(id).status());
        for (String codigo : codigos) {
            assertEquals(DISPONIVEL, mundo.bolsas.porCodigo(codigo).getStatus());
        }
        assertTrue(mundo.eventos.publicados().isEmpty());
    }

    @Test
    void reservaAlocaARequisicaoEAvisaOMonitoramento() {
        var resposta = reservar("B102", "B101");
        assertEquals(StatusRequisicao.ALOCADA, resposta.status());
        assertEquals(List.of("B101", "B102"), resposta.codigosBolsas());
        assertEquals(RESERVADA, mundo.bolsas.porCodigo("B101").getStatus());
        assertEquals(RESERVADA, mundo.bolsas.porCodigo("B102").getStatus());
        assertEquals(List.of(new ReservaConfirmada(id)), mundo.eventos.publicados());
    }

    @Test
    void bolsaIncompativelRecusaTudo() {
        var erro = assertThrows(RegraDeNegocioException.class, () -> reservar("B101", "B103"));
        assertEquals("A bolsa B103 não está mais elegível; consulte nova proposta", erro.getMessage());
        nadaMudou("B101", "B103");
    }

    @Test
    void bolsaVencidaRecusaTudo() {
        assertThrows(RegraDeNegocioException.class, () -> reservar("B101", "VENCIDA"));
        nadaMudou("B101", "VENCIDA");
    }

    @Test
    void codigosRepetidosOuEmQuantidadeErradaSaoDadosInvalidos() {
        var erro = assertThrows(DadoInvalidoException.class, () -> reservar("B101", "B101"));
        assertEquals("Informe bolsas distintas na quantidade solicitada", erro.getMessage());
        assertThrows(DadoInvalidoException.class, () -> reservar("B101"));
        nadaMudou("B101");
    }

    @Test
    void bolsaInexistente() {
        var erro = assertThrows(RecursoNaoEncontradoException.class, () -> reservar("B101", "NAO_EXISTE"));
        assertEquals("Bolsa não encontrada", erro.getMessage());
        nadaMudou("B101");
    }

    @Test
    void requisicaoJaAlocadaNaoAceitaNovaReserva() {
        reservar("B101", "B102");
        var erro = assertThrows(RegraDeNegocioException.class, () -> reservar("B101", "B102"));
        assertEquals("Requisição já alocada", erro.getMessage());
        assertEquals(1, mundo.eventos.publicados().size());
    }

    @Test
    void requisicaoInexistente() {
        var erro = assertThrows(RecursoNaoEncontradoException.class, () -> mundo.confirmarReserva()
            .executar(99L, new ConfirmacaoReserva(List.of("B101", "B102"))));
        assertEquals("Requisição não encontrada", erro.getMessage());
    }
}
