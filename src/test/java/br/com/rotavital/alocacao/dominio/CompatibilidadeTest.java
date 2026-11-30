package br.com.rotavital.alocacao.dominio;

import static br.com.rotavital.alocacao.dominio.TipoComponente.CONCENTRADO_HEMACIAS;
import static br.com.rotavital.alocacao.dominio.TipoComponente.PLAQUETAS;
import static br.com.rotavital.alocacao.dominio.TipoComponente.PLASMA;
import static br.com.rotavital.alocacao.dominio.TipoSanguineo.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Compatibilidade como estratégia escolhida pelo componente (regras didáticas,
 * sem validação clínica). O gabarito abaixo é a matriz que o projeto já adotava.
 */
class CompatibilidadeTest {

    private static final Map<TipoSanguineo, Set<TipoSanguineo>> DOADORES_DE_HEMACIAS = Map.of(
        O_NEGATIVO, Set.of(O_NEGATIVO),
        O_POSITIVO, Set.of(O_NEGATIVO, O_POSITIVO),
        A_NEGATIVO, Set.of(O_NEGATIVO, A_NEGATIVO),
        A_POSITIVO, Set.of(O_NEGATIVO, O_POSITIVO, A_NEGATIVO, A_POSITIVO),
        B_NEGATIVO, Set.of(O_NEGATIVO, B_NEGATIVO),
        B_POSITIVO, Set.of(O_NEGATIVO, O_POSITIVO, B_NEGATIVO, B_POSITIVO),
        AB_NEGATIVO, Set.of(O_NEGATIVO, A_NEGATIVO, B_NEGATIVO, AB_NEGATIVO),
        AB_POSITIVO, Set.of(TipoSanguineo.values()));

    static Stream<Arguments> todasAsCombinacoes() {
        return Stream.of(TipoComponente.values()).flatMap(componente ->
            Stream.of(TipoSanguineo.values()).flatMap(receptor ->
                Stream.of(TipoSanguineo.values()).map(doador -> Arguments.of(
                    componente, doador, receptor,
                    componente == CONCENTRADO_HEMACIAS
                        ? DOADORES_DE_HEMACIAS.get(receptor).contains(doador)
                        : doador == receptor))));
    }

    @ParameterizedTest(name = "{0}: {1} doa para {2}? {3}")
    @MethodSource("todasAsCombinacoes")
    void cadaComponenteAplicaASuaRegra(TipoComponente componente, TipoSanguineo doador,
                                       TipoSanguineo receptor, boolean esperado) {
        assertEquals(esperado, componente.compativel(doador, receptor));
    }

    @Test
    void hemaciasCombinamGrupoAboEFatorRh() {
        RegraDeCompatibilidade regra = new CompatibilidadeHemacias();
        assertTrue(regra.compativel(O_NEGATIVO, B_POSITIVO), "O− doa para todos");
        assertTrue(regra.compativel(A_NEGATIVO, AB_POSITIVO), "AB+ recebe de todos");
        assertFalse(regra.compativel(B_POSITIVO, A_POSITIVO), "grupo ABO incompatível");
        assertFalse(regra.compativel(O_POSITIVO, A_NEGATIVO), "Rh positivo não doa para negativo");
    }

    @Test
    void plasmaEPlaquetasExigemTipoIdentico() {
        RegraDeCompatibilidade regra = new CompatibilidadeTipoIdentico();
        assertTrue(regra.compativel(A_POSITIVO, A_POSITIVO));
        assertFalse(regra.compativel(O_NEGATIVO, A_POSITIVO));
    }

    @Test
    void cadaComponenteDeclaraASuaEstrategia() {
        assertInstanceOf(CompatibilidadeHemacias.class, CONCENTRADO_HEMACIAS.getRegraDeCompatibilidade());
        assertInstanceOf(CompatibilidadeTipoIdentico.class, PLASMA.getRegraDeCompatibilidade());
        assertInstanceOf(CompatibilidadeTipoIdentico.class, PLAQUETAS.getRegraDeCompatibilidade());
    }
}
