package br.com.rotavital.alocacao.aplicacao;

import static br.com.rotavital.alocacao.dominio.StatusBolsa.DISPONIVEL;
import static br.com.rotavital.alocacao.dominio.StatusBolsa.RESERVADA;
import static br.com.rotavital.alocacao.dominio.TipoComponente.PLAQUETAS;
import static br.com.rotavital.alocacao.dominio.TipoSanguineo.AB_POSITIVO;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import br.com.rotavital.alocacao.aplicacao.memoria.CenarioDeAlocacao;
import br.com.rotavital.alocacao.dominio.BolsaHemoComponente;

class ConsultarEstoqueTest {

    private static final LocalDate HOJE = LocalDate.of(2026, 12, 1);
    private final CenarioDeAlocacao mundo = new CenarioDeAlocacao(HOJE);

    @Test
    void informaQuaisBolsasEstaoVencidasEDisponiveisHoje() {
        mundo.bolsas.salvar(new BolsaHemoComponente("OK", PLAQUETAS, AB_POSITIVO, HOJE, DISPONIVEL));
        mundo.bolsas.salvar(new BolsaHemoComponente("VENCIDA", PLAQUETAS, AB_POSITIVO, HOJE.minusDays(1), DISPONIVEL));
        mundo.bolsas.salvar(new BolsaHemoComponente("RESERVADA", PLAQUETAS, AB_POSITIVO, HOJE.plusDays(2), RESERVADA));

        Map<String, BolsaResposta> estoque = mundo.consultarEstoque().executar().stream()
            .collect(Collectors.toMap(BolsaResposta::codigo, Function.identity()));

        assertEquals(3, estoque.size());
        assertTrue(estoque.get("OK").disponivel());
        assertFalse(estoque.get("OK").vencida());
        assertTrue(estoque.get("VENCIDA").vencida());
        assertFalse(estoque.get("VENCIDA").disponivel());
        assertFalse(estoque.get("RESERVADA").disponivel());
    }
}
