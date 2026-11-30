# Entrega final de Engenharia de Software (01/12/2026)

Refatoração do módulo de **Alocação** do Rota Vital (requisição, proposta e reserva
de bolsas) com domínio rico, Clean Architecture, TDD, BDD e SDD, e uma esteira de
CI/CD que garante tudo isso a cada mudança. O trabalho foi feito na branch
`001-alocacao-dominio-rico` e entra na `main` por pull request, com a esteira verde e
sem squash, para que os commits do TDD continuem visíveis (decisão D9).

## Onde está cada cobrança

| Cobrança | O que foi feito | Onde ver |
|---|---|---|
| DDD e modelo rico, sem entidades anêmicas | As regras moram nas entidades e nos objetos de valor: a requisição se valida ao nascer e aloca tudo ou nada; a bolsa decide se está vencida, disponível e elegível; o tipo sanguíneo conhece grupo ABO e fator Rh | [`alocacao/dominio`](../../src/main/java/br/com/rotavital/alocacao/dominio) |
| Camadas e Clean Architecture | Domínio, aplicação (casos de uso sem Spring), adaptadores e infraestrutura, com portas. O ArchUnit quebra o build se uma dependência apontar para fora | [plano](../../specs/001-alocacao-dominio-rico/plan.md), [`CamadasDaAlocacaoTest`](../../src/test/java/br/com/rotavital/arquitetura/CamadasDaAlocacaoTest.java) |
| Planejamento da refatoração | Fases, tarefas e registro de andamento com o commit de cada passo | [tarefas](../../specs/001-alocacao-dominio-rico/tasks.md) |
| TDD, cobertura atual e planejada | Cada regra nasceu de um teste vermelho (sequência no Git abaixo). Cobertura medida antes e depois, com mínimo na esteira | [cobertura](#cobertura) |
| SDD (Spec-Driven Development) | Constituição, especificação, plano, tarefas e máquina de estados. Toda mudança grande foi documentada antes de ser feita | [`.specify`](../../.specify/memory/constitution.md), [`specs/001-alocacao-dominio-rico`](../../specs/001-alocacao-dominio-rico) |
| BDD | 24 cenários Gherkin em português, um por caminho da máquina de estados, rodando no `mvn verify` | [`features/alocacao`](../../src/test/resources/features/alocacao), [máquina de estados](../../specs/001-alocacao-dominio-rico/maquina-de-estados.md) |
| CI/CD e DevOps | GitHub Actions: compila, roda testes, BDD e ArchUnit, confere a cobertura mínima e publica os relatórios; na `main`, publica a imagem Docker no GHCR | [`ci.yml`](../../.github/workflows/ci.yml) |

## Antes e depois

| Antes | Depois |
|---|---|
| A compatibilidade ficava num serviço e comparava pedaços do nome do enum (`name().split("_")`) | `TipoSanguineo` é objeto de valor com `GrupoAbo` e `FatorRh`; cada `TipoComponente` aponta para a sua `RegraDeCompatibilidade` (Strategy) |
| A requisição aceitava qualquer dado; quem validava era o DTO da web | A `Requisicao` recusa dados inválidos no construtor e só aloca um lote inteiro de bolsas elegíveis |
| A elegibilidade e a ordem FEFO ficavam no `AlocacaoService` | `BolsaHemoComponente.elegivelPara` e o serviço de domínio `SelecaoFefo` |
| `LocalDate.now()` dentro da entidade e do serviço | O relógio é injetado; o domínio recebe a data como parâmetro |
| Serviços lançavam `ResponseStatusException` (HTTP dentro da regra) | O domínio lança `DadoInvalidoException`, `RegraDeNegocioException` e `RecursoNaoEncontradoException`; o adaptador web traduz para 400, 409 e 404 |
| A requisição apontava para a entidade `User` | Referência por identidade (`usuarioId`), sem mudar a tabela |
| A API recebia e devolvia a entidade JPA | DTOs de entrada com Bean Validation e respostas próprias |
| Bean Validation na entidade da bolsa | Invariantes no construtor e regra de cadastro no caso de uso (corrigiu um bug, abaixo) |

Endpoints, telas, códigos HTTP e tabelas continuam os mesmos.

## Arquitetura da Alocação

```mermaid
flowchart LR
    subgraph Adaptadores
        WEB["web<br/>AlocacaoController, EstoqueController<br/>TratamentoDeErrosDaAlocacao"]
        TELAS["telas<br/>TelasController"]
        PERS["persistencia<br/>RequisicoesJpa, BolsasJpa, SolicitantesJpa"]
    end
    subgraph Infraestrutura
        CFG["AlocacaoConfig<br/>TransacoesSpring, PublicadorDeEventosSpring"]
    end
    subgraph Aplicação
        UC["6 casos de uso<br/>portas Solicitantes, Transacoes, PublicadorDeEventos"]
    end
    subgraph Domínio
        DOM["Requisicao, BolsaHemoComponente, TipoSanguineo<br/>RegraDeCompatibilidade, SelecaoFefo, ReservaConfirmada<br/>portas Requisicoes e Bolsas"]
    end
    WEB --> UC
    TELAS --> UC
    UC --> DOM
    PERS -. implementa .-> DOM
    CFG -. implementa e monta .-> UC
```

Concessão documentada (decisão D1): as entidades mantêm as anotações JPA. Separá-las
da persistência obrigaria a reescrever a `Remessa` do monitoramento, e ficou como
próximo passo.

## TDD no histórico do Git

| Ciclo | Teste vermelho | Código verde | Refatoração |
|---|---|---|---|
| Tipo sanguíneo e compatibilidade | `b9d6993` | `f6e6db0` | `672a2c4` |
| Bolsa com regras por data | `7019c1e` | `80e936b` | — |
| Requisição com invariantes e alocação tudo ou nada | `c6b4964` | `e46e62a` | — |
| Seleção FEFO no domínio | `0547bcb` | `7b50a16` | `0b43ef1` |
| Casos de uso com adaptadores em memória | `4cbd98e` | `8c39895` e `2e251e3` | `c91be73` |
| Bug da bolsa vencida no transporte | `f1fa3f2` | `d396581` | — |
| Cenários BDD | `2897506` | `c8892cc` | — |

### Bug encontrado pela refatoração

Com `@FutureOrPresent` na entidade, o Hibernate validava a bolsa também nas
atualizações. Se uma bolsa vencesse com a remessa a caminho, a leitura de temperatura
que disparava o alerta térmico tentava bloqueá-la, a validação falhava e o alerta se
perdia. O teste `alertaBloqueiaInclusiveBolsaQueVenceuDuranteOTransporte` reproduziu o
erro (`f1fa3f2`) antes da correção (`d396581`).

## Cobertura

Medida com o JaCoCo. Os relatórios completos estão em
[`cobertura-antes.csv`](cobertura-antes.csv) e [`cobertura-depois.csv`](cobertura-depois.csv).

| Escopo | Linhas antes | Linhas depois | Ramos antes | Ramos depois |
|---|---|---|---|---|
| Projeto inteiro | 95,7% | 96,0% | 83,2% | 84,7% |
| `alocacao.dominio` | — | 100% | — | 100% |
| `alocacao.aplicacao` | — | 100% | — | 95% |

Antes, domínio e aplicação da Alocação não existiam como pacotes: as regras estavam
espalhadas em `model` e `service`.

**Planejada:**

- garantida pela esteira: o `mvn verify` falha se o projeto ficar abaixo de 95% das
  linhas ou 83% dos ramos, ou se o domínio ou a aplicação da Alocação ficarem abaixo
  de 90% das linhas;
- próximas etapas: o mesmo mínimo de 90% vale para o domínio e a aplicação de
  Monitoramento e Rota quando forem levados para as camadas.

Testes de agora: 396 testes JUnit, sendo 4 regras do ArchUnit e 1 teste que roda os 24
cenários do Cucumber.

## Esteira de CI/CD

```mermaid
flowchart LR
    PUSH["push ou pull request"] --> BUILD["mvn verify<br/>testes, BDD, ArchUnit<br/>e cobertura mínima"]
    BUILD --> REL["relatórios como artefatos<br/>JaCoCo, testes e Cucumber"]
    BUILD -- falhou --> FALHA["build vermelho"]
    BUILD -- "passou e é push na main" --> IMG["imagem Docker<br/>publicada no GHCR"]
```

Os relatórios são publicados mesmo quando o build falha, para mostrar o motivo.

## Como rodar

```bash
./mvnw verify          # Windows: .\mvnw.cmd verify
```

| Relatório | Arquivo |
|---|---|
| Cobertura | `target/site/jacoco/index.html` |
| Cenários BDD | `target/cucumber/alocacao.html` |
| Testes | `target/surefire-reports/` |

Na esteira, os três relatórios ficam como artefatos de cada execução.

## Próximos passos

1. Levar Monitoramento e Rota para a mesma estrutura de camadas.
2. Separar as entidades JPA do domínio (Clean Architecture estrita) e fazer a
   `Remessa` referenciar a requisição pelo ID.
3. Trocar `ddl-auto=update` por migrações versionadas (Flyway).
4. Rodar os testes de integração contra PostgreSQL real (Testcontainers).
5. Deploy contínuo da imagem publicada no GHCR.
6. Decidir a questão em aberto QA-001: preservar o doador universal O− na proposta.
