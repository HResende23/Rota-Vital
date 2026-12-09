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

import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

/** FEFO: first expired, first out. A proposta usa primeiro as bolsas que vencem antes. */
class SelecaoFefoTest {

    private static final LocalDate HOJE = LocalDate.of(2026, 12, 1);
    private final SelecaoFefo fefo = new SelecaoFefo();

    private Requisicao requisicao(int quantidade) {
        return new Requisicao(1L, "Hospital Aurora", CONCENTRADO_HEMACIAS, A_POSITIVO, quantidade);
    }

    private BolsaHemoComponente bolsa(String codigo, TipoComponente componente, TipoSanguineo tipo,
                                      int dias, StatusBolsa status) {
        return new BolsaHemoComponente(codigo, componente, tipo, HOJE.plusDays(dias), status);
    }

    private BolsaHemoComponente bolsa(String codigo, int dias) {
        return bolsa(codigo, CONCENTRADO_HEMACIAS, A_POSITIVO, dias, DISPONIVEL);
    }

    private List<String> codigos(List<BolsaHemoComponente> bolsas) {
        return bolsas.stream().map(BolsaHemoComponente::getCodigo).toList();
    }

    @Test
    void escolheAsQueVencemPrimeiroELimitaAQuantidade() {
        var selecionadas = fefo.selecionar(requisicao(2),
            List.of(bolsa("B103", 20), bolsa("B101", 5), bolsa("B102", 7)), HOJE);
        assertEquals(List.of("B101", "B102"), codigos(selecionadas));
    }

    @Test
    void desempataPeloCodigo() {
        var selecionadas = fefo.selecionar(requisicao(2),
            List.of(bolsa("B2", 3), bolsa("B1", 3), bolsa("B0", 4)), HOJE);
        assertEquals(List.of("B1", "B2"), codigos(selecionadas));
    }

    @Test
    void ignoraBolsasInelegiveis() {
        var candidatas = List.of(
            bolsa("INCOMPATIVEL", CONCENTRADO_HEMACIAS, B_POSITIVO, 1, DISPONIVEL),
            bolsa("RESERVADA", CONCENTRADO_HEMACIAS, A_POSITIVO, 1, RESERVADA),
            bolsa("BLOQUEADA", CONCENTRADO_HEMACIAS, A_POSITIVO, 1, INDISPONIVEL),
            bolsa("PLASMA", PLASMA, A_POSITIVO, 1, DISPONIVEL),
            bolsa("VENCIDA", CONCENTRADO_HEMACIAS, A_POSITIVO, -1, DISPONIVEL),
            bolsa("O_NEGATIVO", CONCENTRADO_HEMACIAS, O_NEGATIVO, 9, DISPONIVEL));
        assertEquals(List.of("O_NEGATIVO"), codigos(fefo.selecionar(requisicao(3), candidatas, HOJE)));
    }

    @Test
    void devolveMenosQuandoNaoHaBolsasSuficientes() {
        assertEquals(1, fefo.selecionar(requisicao(3), List.of(bolsa("B1", 1)), HOJE).size());
        assertEquals(0, fefo.selecionar(requisicao(1), List.of(), HOJE).size());
    }

    @Test
    void bolsaQueVenceHojeAindaEntraEVemPrimeiro() {
        var selecionadas = fefo.selecionar(requisicao(2),
            List.of(bolsa("AMANHA", 1), bolsa("HOJE", 0), bolsa("ONTEM", -1)), HOJE);
        assertEquals(List.of("HOJE", "AMANHA"), codigos(selecionadas));
    }

    @Test
    void propostaSoConsultaENaoMudaASituacaoDasBolsas() {
        var candidatas = List.of(bolsa("B1", 1), bolsa("B2", 2));
        fefo.selecionar(requisicao(2), candidatas, HOJE);
        candidatas.forEach(bolsa -> assertEquals(DISPONIVEL, bolsa.getStatus()));
    }
}
