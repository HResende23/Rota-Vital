package br.com.rotavital.arquitetura;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.Architectures.layeredArchitecture;

import java.time.LocalDate;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;

/**
 * Regras de dependência da Alocação (Clean Architecture pragmática). Se alguém usar o
 * Spring num caso de uso, ou um adaptador no domínio, o build quebra aqui.
 */
class CamadasDaAlocacaoTest {

    private static final String DOMINIO = "br.com.rotavital.alocacao.dominio..";
    private static final String APLICACAO = "br.com.rotavital.alocacao.aplicacao..";
    private static final String ADAPTADORES = "br.com.rotavital.alocacao.adaptadores..";
    private static final String INFRAESTRUTURA = "br.com.rotavital.alocacao.infraestrutura..";

    /** Só o código de produção: os testes podem usar o que quiserem. */
    private static final JavaClasses PRODUCAO = new ClassFileImporter()
        .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
        .importPackages("br.com.rotavital");

    @Test
    void dominioSoConheceJavaEAsAnotacoesJpa() {
        classes().that().resideInAPackage(DOMINIO)
            .should().onlyDependOnClassesThat().resideInAnyPackage("java..", "jakarta.persistence..", DOMINIO)
            .because("o domínio não depende de framework; as anotações JPA são a concessão da decisão D1")
            .check(PRODUCAO);
    }

    @Test
    void aplicacaoNaoConheceSpringHttpNemBanco() {
        classes().that().resideInAPackage(APLICACAO)
            .should().onlyDependOnClassesThat().resideInAnyPackage("java..", DOMINIO, APLICACAO)
            .because("os casos de uso falam com o mundo só por portas (decisão D5)")
            .check(PRODUCAO);
    }

    @Test
    void dependenciasApontamParaDentro() {
        layeredArchitecture().consideringOnlyDependenciesInLayers()
            .layer("Domínio").definedBy(DOMINIO)
            .layer("Aplicação").definedBy(APLICACAO)
            .layer("Adaptadores").definedBy(ADAPTADORES)
            .layer("Infraestrutura").definedBy(INFRAESTRUTURA)
            .whereLayer("Infraestrutura").mayNotBeAccessedByAnyLayer()
            .whereLayer("Adaptadores").mayOnlyBeAccessedByLayers("Infraestrutura")
            .whereLayer("Aplicação").mayOnlyBeAccessedByLayers("Adaptadores", "Infraestrutura")
            .whereLayer("Domínio").mayOnlyBeAccessedByLayers("Aplicação", "Adaptadores", "Infraestrutura")
            .check(PRODUCAO);
    }

    @Test
    void hojeVemDoRelogioInjetado() {
        noClasses().that().resideInAnyPackage(DOMINIO, APLICACAO)
            .should().callMethod(LocalDate.class, "now")
            .orShould().callMethod(LocalDateTime.class, "now")
            .because("a data de hoje vem do Clock da aplicação, para os testes controlarem o tempo (D7)")
            .check(PRODUCAO);
    }
}
