package br.com.rotavital;

import br.com.rotavital.alocacao.dominio.*;

import br.com.rotavital.model.*;
import org.junit.jupiter.api.Test;
import java.time.LocalDate;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static br.com.rotavital.alocacao.dominio.TipoComponente.CONCENTRADO_HEMACIAS;
import static br.com.rotavital.alocacao.dominio.TipoSanguineo.A_POSITIVO;

class DominioTests {
    private BolsaHemoComponente bolsa(String codigo, int dias, StatusBolsa status) {
        return new BolsaHemoComponente(codigo, CONCENTRADO_HEMACIAS, A_POSITIVO,
            LocalDate.now().plusDays(dias), status);
    }

    @Test
    void alocacaoPreservaVinculosEImpedeNovaAlocacao() {
        var requisicao = new Requisicao(new User("Ana", "ana@example.com"), "Hospital", CONCENTRADO_HEMACIAS, A_POSITIVO, 1);
        var bolsa = bolsa("B1", 1, StatusBolsa.RESERVADA);
        requisicao.alocar(List.of(bolsa));
        assertEquals(StatusRequisicao.ALOCADA, requisicao.getStatus());
        assertEquals(List.of(bolsa), requisicao.getBolsas());
        assertThrows(UnsupportedOperationException.class, () -> requisicao.getBolsas().clear());
        assertThrows(IllegalStateException.class, () -> requisicao.alocar(List.of(bolsa)));
    }

    @Test
    void rejeitaQuantidadeInsuficienteSemAlterarRequisicao() {
        var requisicao = new Requisicao(new User("Ana", "ana@example.com"), "Hospital", CONCENTRADO_HEMACIAS, A_POSITIVO, 2);
        assertThrows(IllegalStateException.class,
            () -> requisicao.alocar(List.of(bolsa("B1", 1, StatusBolsa.RESERVADA))));
        assertEquals(StatusRequisicao.PENDENTE_ALOCACAO, requisicao.getStatus());
        assertTrue(requisicao.getBolsas().isEmpty());
    }

}
