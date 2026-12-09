package br.com.rotavital.alocacao.dominio;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** O tipo sanguíneo é um objeto de valor: grupo ABO mais fator Rh. */
class TipoSanguineoTest {

    @ParameterizedTest(name = "{0}: grupo {1}, Rh {2}")
    @CsvSource({
        "A_POSITIVO,  A,  POSITIVO, A+",
        "A_NEGATIVO,  A,  NEGATIVO, A−",
        "B_POSITIVO,  B,  POSITIVO, B+",
        "B_NEGATIVO,  B,  NEGATIVO, B−",
        "AB_POSITIVO, AB, POSITIVO, AB+",
        "AB_NEGATIVO, AB, NEGATIVO, AB−",
        "O_POSITIVO,  O,  POSITIVO, O+",
        "O_NEGATIVO,  O,  NEGATIVO, O−"
    })
    void expoeGrupoAboEFatorRh(TipoSanguineo tipo, GrupoAbo grupo, FatorRh fator, String rotulo) {
        assertEquals(grupo, tipo.getGrupo());
        assertEquals(fator, tipo.getFator());
        assertEquals(rotulo, tipo.getRotulo());
    }

    @Test
    void tipoEhEncontradoPeloGrupoEPeloFator() {
        assertEquals(TipoSanguineo.AB_NEGATIVO, TipoSanguineo.de(GrupoAbo.AB, FatorRh.NEGATIVO));
        assertEquals(TipoSanguineo.O_POSITIVO, TipoSanguineo.de(GrupoAbo.O, FatorRh.POSITIVO));
    }
}
