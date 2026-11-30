package br.com.rotavital.alocacao.dominio;

import static br.com.rotavital.alocacao.dominio.StatusBolsa.DISPONIVEL;
import static br.com.rotavital.alocacao.dominio.StatusBolsa.INDISPONIVEL;
import static br.com.rotavital.alocacao.dominio.StatusBolsa.RESERVADA;
import static br.com.rotavital.alocacao.dominio.TipoComponente.CONCENTRADO_HEMACIAS;
import static br.com.rotavital.alocacao.dominio.TipoComponente.PLASMA;
import static br.com.rotavital.alocacao.dominio.TipoSanguineo.A_POSITIVO;
import static br.com.rotavital.alocacao.dominio.TipoSanguineo.B_POSITIVO;
import static br.com.rotavital.alocacao.dominio.TipoSanguineo.O_NEGATIVO;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

/** A bolsa decide sozinha se está vencida, disponível e elegível, sempre para uma data informada. */
class BolsaHemoComponenteTest {

    private static final LocalDate HOJE = LocalDate.of(2026, 12, 1);

    private BolsaHemoComponente bolsa(int diasDeValidade, StatusBolsa status) {
        return new BolsaHemoComponente("B1", CONCENTRADO_HEMACIAS, A_POSITIVO,
            HOJE.plusDays(diasDeValidade), status);
    }

    @Test
    void bolsaQueVenceHojeAindaValeHoje() {
        var bolsa = bolsa(0, DISPONIVEL);
        assertFalse(bolsa.estaVencidaEm(HOJE));
        assertTrue(bolsa.estaDisponivelEm(HOJE));
        assertTrue(bolsa.estaVencidaEm(HOJE.plusDays(1)));
    }

    @Test
    void bolsaDisponivelEhReservadaUmaUnicaVez() {
        var bolsa = bolsa(0, DISPONIVEL);
        bolsa.reservar(HOJE);
        assertEquals(RESERVADA, bolsa.getStatus());
        assertThrows(RegraDeNegocioException.class, () -> bolsa.reservar(HOJE));
    }

    @ParameterizedTest
    @EnumSource(StatusBolsa.class)
    void bolsaVencidaNuncaEhReservada(StatusBolsa status) {
        var bolsa = bolsa(-1, status);
        assertTrue(bolsa.estaVencidaEm(HOJE));
        assertFalse(bolsa.estaDisponivelEm(HOJE));
        assertThrows(RegraDeNegocioException.class, () -> bolsa.reservar(HOJE));
        assertEquals(status, bolsa.getStatus());
    }

    @ParameterizedTest
    @EnumSource(value = StatusBolsa.class, names = {"RESERVADA", "INDISPONIVEL"})
    void situacaoImpedeReservaMesmoDentroDaValidade(StatusBolsa status) {
        var bolsa = bolsa(1, status);
        assertFalse(bolsa.estaDisponivelEm(HOJE));
        assertThrows(RegraDeNegocioException.class, () -> bolsa.reservar(HOJE));
        assertEquals(status, bolsa.getStatus());
    }

    @Test
    void bloqueioValeAteParaBolsaJaVencida() {
        var bolsa = bolsa(-3, RESERVADA);
        bolsa.bloquear();
        assertEquals(INDISPONIVEL, bolsa.getStatus());
    }

    @Test
    void elegivelSoComMesmoComponenteTipoCompativelEDisponivel() {
        var oNegativo = new BolsaHemoComponente("B1", CONCENTRADO_HEMACIAS, O_NEGATIVO,
            HOJE.plusDays(2), DISPONIVEL);
        assertTrue(oNegativo.elegivelPara(CONCENTRADO_HEMACIAS, A_POSITIVO, HOJE));
        assertFalse(oNegativo.elegivelPara(PLASMA, A_POSITIVO, HOJE), "outro componente");
        assertFalse(oNegativo.elegivelPara(CONCENTRADO_HEMACIAS, A_POSITIVO, HOJE.plusDays(3)),
            "vencida na data informada");

        var bPositivo = new BolsaHemoComponente("B2", CONCENTRADO_HEMACIAS, B_POSITIVO,
            HOJE.plusDays(2), DISPONIVEL);
        assertFalse(bPositivo.elegivelPara(CONCENTRADO_HEMACIAS, A_POSITIVO, HOJE), "incompatível");
        assertFalse(bolsa(2, RESERVADA).elegivelPara(CONCENTRADO_HEMACIAS, A_POSITIVO, HOJE),
            "já reservada");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = "   ")
    void codigoEhObrigatorio(String codigo) {
        assertThrows(DadoInvalidoException.class, () -> new BolsaHemoComponente(codigo,
            CONCENTRADO_HEMACIAS, A_POSITIVO, HOJE, DISPONIVEL));
    }

    @Test
    void componenteTipoValidadeESituacaoSaoObrigatorios() {
        assertThrows(DadoInvalidoException.class,
            () -> new BolsaHemoComponente("B1", null, A_POSITIVO, HOJE, DISPONIVEL));
        assertThrows(DadoInvalidoException.class,
            () -> new BolsaHemoComponente("B1", CONCENTRADO_HEMACIAS, null, HOJE, DISPONIVEL));
        assertThrows(DadoInvalidoException.class,
            () -> new BolsaHemoComponente("B1", CONCENTRADO_HEMACIAS, A_POSITIVO, null, DISPONIVEL));
        assertThrows(DadoInvalidoException.class,
            () -> new BolsaHemoComponente("B1", CONCENTRADO_HEMACIAS, A_POSITIVO, HOJE, null));
    }

    @Test
    void erroDeDadoEhArgumentoInvalidoEErroDeRegraEhEstadoInvalido() {
        assertTrue(IllegalArgumentException.class.isAssignableFrom(DadoInvalidoException.class));
        assertTrue(IllegalStateException.class.isAssignableFrom(RegraDeNegocioException.class));
    }
}
