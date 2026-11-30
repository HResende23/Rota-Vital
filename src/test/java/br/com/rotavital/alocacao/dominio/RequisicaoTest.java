package br.com.rotavital.alocacao.dominio;

import static br.com.rotavital.alocacao.dominio.StatusBolsa.DISPONIVEL;
import static br.com.rotavital.alocacao.dominio.StatusBolsa.RESERVADA;
import static br.com.rotavital.alocacao.dominio.StatusRequisicao.ALOCADA;
import static br.com.rotavital.alocacao.dominio.StatusRequisicao.PENDENTE_ALOCACAO;
import static br.com.rotavital.alocacao.dominio.TipoComponente.CONCENTRADO_HEMACIAS;
import static br.com.rotavital.alocacao.dominio.TipoSanguineo.A_POSITIVO;
import static br.com.rotavital.alocacao.dominio.TipoSanguineo.B_POSITIVO;
import static br.com.rotavital.alocacao.dominio.TipoSanguineo.O_NEGATIVO;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * A requisição é a raiz do agregado da Alocação: nasce sempre válida e só aceita
 * um lote de bolsas que ela mesma confere, tudo ou nada.
 */
class RequisicaoTest {

    private static final LocalDate HOJE = LocalDate.of(2026, 12, 1);
    private static final Long SOLICITANTE = 10L;

    private Requisicao requisicao(int quantidade) {
        return new Requisicao(SOLICITANTE, "Hospital Aurora", CONCENTRADO_HEMACIAS, A_POSITIVO,
            quantidade);
    }

    private BolsaHemoComponente bolsa(String codigo, TipoSanguineo tipo, int diasDeValidade) {
        return new BolsaHemoComponente(codigo, CONCENTRADO_HEMACIAS, tipo,
            HOJE.plusDays(diasDeValidade), DISPONIVEL);
    }

    @Test
    void nascePendenteSemBolsasEGuardaOSolicitantePeloId() {
        var requisicao = requisicao(2);
        assertEquals(PENDENTE_ALOCACAO, requisicao.getStatus());
        assertTrue(requisicao.getBolsas().isEmpty());
        assertEquals(SOLICITANTE, requisicao.getUsuarioId());
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1, 1001})
    void quantidadeForaDeUmAMilEhRecusada(int quantidade) {
        assertThrows(DadoInvalidoException.class, () -> requisicao(quantidade));
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 1000})
    void limitesDaQuantidadeSaoAceitos(int quantidade) {
        assertEquals(quantidade, requisicao(quantidade).getQuantidade());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = "   ")
    void hospitalEhObrigatorio(String hospital) {
        assertThrows(DadoInvalidoException.class, () -> new Requisicao(SOLICITANTE, hospital,
            CONCENTRADO_HEMACIAS, A_POSITIVO, 1));
    }

    @Test
    void hospitalTemNoMaximoDuzentosCaracteres() {
        assertDoesNotThrow(() -> new Requisicao(SOLICITANTE, "H".repeat(200),
            CONCENTRADO_HEMACIAS, A_POSITIVO, 1));
        assertThrows(DadoInvalidoException.class, () -> new Requisicao(SOLICITANTE,
            "H".repeat(201), CONCENTRADO_HEMACIAS, A_POSITIVO, 1));
    }

    @Test
    void solicitanteComponenteETipoSaoObrigatorios() {
        assertThrows(DadoInvalidoException.class,
            () -> new Requisicao(null, "Hospital", CONCENTRADO_HEMACIAS, A_POSITIVO, 1));
        assertThrows(DadoInvalidoException.class,
            () -> new Requisicao(SOLICITANTE, "Hospital", null, A_POSITIVO, 1));
        assertThrows(DadoInvalidoException.class,
            () -> new Requisicao(SOLICITANTE, "Hospital", CONCENTRADO_HEMACIAS, null, 1));
    }

    @Test
    void alocarReservaAsBolsasEPassaParaAlocada() {
        var requisicao = requisicao(2);
        var oNegativo = bolsa("B101", O_NEGATIVO, 5);
        var aPositivo = bolsa("B102", A_POSITIVO, 7);

        requisicao.alocar(List.of(oNegativo, aPositivo), HOJE);

        assertEquals(ALOCADA, requisicao.getStatus());
        assertEquals(RESERVADA, oNegativo.getStatus());
        assertEquals(RESERVADA, aPositivo.getStatus());
        assertEquals(List.of(oNegativo, aPositivo), requisicao.getBolsas());
        assertThrows(UnsupportedOperationException.class, () -> requisicao.getBolsas().clear());
    }

    @Test
    void requisicaoAlocadaNaoAceitaNovaAlocacao() {
        var requisicao = requisicao(1);
        requisicao.alocar(List.of(bolsa("B1", A_POSITIVO, 1)), HOJE);
        var erro = assertThrows(RegraDeNegocioException.class,
            () -> requisicao.alocar(List.of(bolsa("B2", A_POSITIVO, 1)), HOJE));
        assertEquals("Requisição já alocada", erro.getMessage());
    }

    @Test
    void bolsaIncompativelRecusaOLoteInteiroSemMudarNada() {
        var requisicao = requisicao(2);
        var compativel = bolsa("B1", O_NEGATIVO, 3);
        var incompativel = bolsa("B2", B_POSITIVO, 3);

        var erro = assertThrows(RegraDeNegocioException.class,
            () -> requisicao.alocar(List.of(compativel, incompativel), HOJE));

        assertEquals("A bolsa B2 não está mais elegível; consulte nova proposta", erro.getMessage());
        assertEquals(PENDENTE_ALOCACAO, requisicao.getStatus());
        assertEquals(DISPONIVEL, compativel.getStatus());
        assertEquals(DISPONIVEL, incompativel.getStatus());
        assertTrue(requisicao.getBolsas().isEmpty());
    }

    @Test
    void bolsaVencidaNaDataDaReservaEhRecusada() {
        var requisicao = requisicao(1);
        var vencida = bolsa("B1", A_POSITIVO, -1);
        assertThrows(RegraDeNegocioException.class, () -> requisicao.alocar(List.of(vencida), HOJE));
        assertEquals(DISPONIVEL, vencida.getStatus());
    }

    @Test
    void quantidadeDiferenteDaPedidaEhRecusada() {
        var requisicao = requisicao(2);
        var erro = assertThrows(DadoInvalidoException.class,
            () -> requisicao.alocar(List.of(bolsa("B1", A_POSITIVO, 1)), HOJE));
        assertEquals("Informe bolsas distintas na quantidade solicitada", erro.getMessage());
        assertEquals(PENDENTE_ALOCACAO, requisicao.getStatus());
    }

    @Test
    void mesmaBolsaDuasVezesEhRecusada() {
        var requisicao = requisicao(2);
        var bolsa = bolsa("B1", A_POSITIVO, 1);
        assertThrows(DadoInvalidoException.class, () -> requisicao.alocar(List.of(bolsa, bolsa), HOJE));
        assertEquals(DISPONIVEL, bolsa.getStatus());
    }
}
