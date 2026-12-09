package br.com.rotavital.alocacao.bdd;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.cucumber.core.cli.Main;
import org.junit.jupiter.api.Test;

/**
 * Roda os cenários Gherkin de features/alocacao com o Cucumber, dentro do `mvn verify`.
 * O Cucumber é chamado pela linha de comando porque o motor dele para o JUnit Platform
 * é compilado para uma versão do JUnit mais nova que a do Spring Boot (decisão D8).
 * Passo sem definição ou cenário com falha devolvem status diferente de zero.
 */
class CenariosBddTest {

    @Test
    void cenariosDaAlocacaoPassam() {
        byte status = Main.run(new String[] {
            "--glue", "br.com.rotavital.alocacao.bdd",
            "--plugin", "pretty",
            "--plugin", "html:target/cucumber/alocacao.html",
            "--plugin", "junit:target/cucumber/alocacao.xml",
            "--monochrome",
            "classpath:features/alocacao"
        }, Thread.currentThread().getContextClassLoader());
        assertEquals(0, status,
            "Algum cenário BDD falhou ou tem passo sem definição; veja target/cucumber/alocacao.html");
    }
}
