package br.com.rotavital.alocacao.aplicacao;

import static br.com.rotavital.alocacao.dominio.StatusBolsa.DISPONIVEL;
import static br.com.rotavital.alocacao.dominio.StatusBolsa.RESERVADA;
import static br.com.rotavital.alocacao.dominio.TipoComponente.PLASMA;
import static br.com.rotavital.alocacao.dominio.TipoSanguineo.O_NEGATIVO;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import br.com.rotavital.alocacao.aplicacao.memoria.CenarioDeAlocacao;
import br.com.rotavital.alocacao.dominio.DadoInvalidoException;

/** Substitui o antigo EstoqueServiceTests, agora sem Mockito e sem Spring. */
class CadastrarBolsaTest {

    private static final LocalDate HOJE = LocalDate.of(2026, 12, 1);
    private final CenarioDeAlocacao mundo = new CenarioDeAlocacao(HOJE);

    private NovaBolsa bolsa(LocalDate validade, String codigo) {
        return new NovaBolsa(codigo, PLASMA, O_NEGATIVO, validade, DISPONIVEL);
    }

    @Test
    void cadastraBolsaQueVenceHoje() {
        var resposta = mundo.cadastrarBolsa().executar(bolsa(HOJE, "B1"));
        assertEquals("B1", resposta.codigo());
        assertEquals(DISPONIVEL, mundo.bolsas.porCodigo("B1").getStatus());
    }

    @Test
    void codigoRepetidoNaoSobrescreveABolsaOriginal() {
        mundo.cadastrarBolsa().executar(bolsa(HOJE, "B1"));
        var erro = assertThrows(DadoInvalidoException.class, () -> mundo.cadastrarBolsa()
            .executar(new NovaBolsa("B1", PLASMA, O_NEGATIVO, HOJE.plusDays(3), RESERVADA)));
        assertEquals("Já existe uma bolsa cadastrada com o código B1", erro.getMessage());
        assertEquals(HOJE, mundo.bolsas.porCodigo("B1").getValidade());
        assertEquals(DISPONIVEL, mundo.bolsas.porCodigo("B1").getStatus());
    }

    @Test
    void bolsaJaVencidaNaoEntraNoEstoque() {
        var erro = assertThrows(DadoInvalidoException.class,
            () -> mundo.cadastrarBolsa().executar(bolsa(HOJE.minusDays(1), "B1")));
        assertEquals("A validade não pode estar no passado", erro.getMessage());
        assertEquals(0, mundo.bolsas.todas().size());
    }

    @Test
    void falhaDePersistenciaChegaAQuemChamou() {
        var falha = new IllegalStateException("banco fora do ar");
        mundo.bolsas.falharAoSalvar(falha);
        assertSame(falha, assertThrows(IllegalStateException.class,
            () -> mundo.cadastrarBolsa().executar(bolsa(HOJE, "B1"))));
    }
}
