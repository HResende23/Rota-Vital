# Plano de implementação: Alocação com domínio rico e Clean Architecture

**Funcionalidade**: `001-alocacao-dominio-rico` · **Spec**: [spec.md](spec.md) · **Tarefas**: [tasks.md](tasks.md)

## Resumo

Levar as regras da Alocação para o domínio e reorganizar o módulo em camadas
(domínio, aplicação, adaptadores e infraestrutura), sem mudar endpoints, telas,
códigos HTTP nem tabelas. Monitoramento e Rota continuam onde estão e passam a
importar os tipos do domínio da Alocação.

## Contexto técnico

| Item | Escolha |
|---|---|
| Linguagem | Java 17 |
| Framework | Spring Boot 4.1.1 (Web MVC, Data JPA, Security, Thymeleaf) |
| Banco | PostgreSQL 17 (produção) e H2 em modo PostgreSQL (testes) |
| Testes | JUnit 6, Mockito, MockMvc, Cucumber 8.0.4 (BDD), ArchUnit 1.5.1 |
| Cobertura | JaCoCo 0.8.15, com limite mínimo verificado no `mvn verify` |
| Esteira | GitHub Actions (`.github/workflows/ci.yml`) |

## Verificação da constituição

| Princípio | Como o plano atende |
|---|---|
| I. O domínio manda | Invariantes, elegibilidade, compatibilidade e seleção FEFO passam para o domínio. |
| II. Dependência para dentro | Pacotes por camada e regras do ArchUnit. Concessão: entidades mantêm anotações JPA (decisão D1). |
| III. Teste antes do código | Cada classe de domínio nasce de um teste; cenários Gherkin cobrem as histórias. |
| IV. Esteira | CI com testes, ArchUnit e cobertura mínima; CD da imagem Docker na `main`. |
| V. Mudança segura | Testes de integração existentes continuam valendo como rede de segurança. |

## Estrutura

```text
src/main/java/br/com/rotavital/alocacao/
├── dominio/                    regras de negócio, sem Spring
│   ├── Requisicao, BolsaHemoComponente            entidades (raiz de agregado e entidade)
│   ├── TipoSanguineo, GrupoAbo, FatorRh           objeto de valor
│   ├── TipoComponente, FaixaTermica               componente e faixa térmica
│   ├── RegraDeCompatibilidade + 2 estratégias     compatibilidade por componente
│   ├── SelecaoFefo                                serviço de domínio
│   ├── ReservaConfirmada                          evento de domínio
│   ├── Requisicoes, Bolsas                        portas de repositório
│   └── DadoInvalidoException, RegraDeNegocioException, RecursoNaoEncontradoException
├── aplicacao/                  casos de uso, sem Spring e sem HTTP
│   ├── CadastrarRequisicao, ConsultarRequisicoes, ProporAlocacao, ConfirmarReserva
│   ├── CadastrarBolsa, ConsultarEstoque
│   ├── NovaRequisicao, ConfirmacaoReserva, NovaBolsa          entradas
│   ├── RequisicaoResposta, PropostaAlocacao, BolsaResposta    saídas
│   └── Solicitantes, Transacoes, PublicadorDeEventos          portas
├── adaptadores/
│   ├── web/                    AlocacaoController, EstoqueController, TratamentoDeErros, DTOs com Bean Validation
│   └── persistencia/           repositórios Spring Data e implementações das portas
└── infraestrutura/             AlocacaoConfig (beans), transações e eventos com Spring

src/test/java/br/com/rotavital/
├── alocacao/dominio/           testes de unidade do domínio (TDD)
├── alocacao/aplicacao/         casos de uso com adaptadores em memória
├── alocacao/bdd/               passos do Cucumber
├── arquitetura/                regras do ArchUnit
└── (testes existentes)         integração com MockMvc, mantidos
src/test/resources/features/    cenários Gherkin em português
```

## Decisões

**D1. Clean Architecture pragmática.** As entidades mantêm as anotações JPA. Separar
entidades de persistência com conversores obrigaria a reescrever a `Remessa`, que
aponta para a `Requisicao` e bloqueia as bolsas dela, e não cabe nesta entrega. O
ArchUnit libera só `jakarta.persistence` no domínio. Fica como próximo passo.

**D2. Referência entre agregados por identidade.** A `Requisicao` guarda o
`usuarioId` em vez da entidade `User`. A coluna `usuario_id` é a mesma, então a
tabela não muda.

**D3. Validação no lugar certo.** Invariantes ficam no construtor das entidades.
A regra de cadastro (não aceitar bolsa já vencida) fica no caso de uso. As anotações
de Bean Validation saem da entidade e ficam nos DTOs da web. Isso corrige um bug
latente: com `@FutureOrPresent` na entidade, o Hibernate validava também nas
atualizações, e uma bolsa que vencesse no estoque não podia mais ser bloqueada nem
alterada.

**D4. Compatibilidade como Strategy.** Cada `TipoComponente` aponta para a sua
`RegraDeCompatibilidade`. Um componente novo traz a sua regra sem alterar as
existentes (aberto/fechado), e o domínio usa grupo ABO e fator Rh em vez de
comparar pedaços do nome do enum.

**D5. Casos de uso sem Spring.** Transação e publicação de eventos entram como
portas (`Transacoes`, `PublicadorDeEventos`), implementadas na infraestrutura com
`TransactionTemplate` e `ApplicationEventPublisher`. Os beans são declarados em
`AlocacaoConfig`, sem anotações do Spring nas classes da aplicação.

**D6. Erros do domínio.** `DadoInvalidoException` (400), `RecursoNaoEncontradoException`
(404) e `RegraDeNegocioException` (409) são traduzidas por um `@RestControllerAdvice`
na API e viram mensagens nas telas. As mensagens são as mesmas de antes.

**D7. Relógio injetado.** A data de hoje vem do `Clock` da aplicação, passado aos
casos de uso. O domínio recebe a data como parâmetro e não chama `LocalDate.now()`.

**D8. BDD sem subir o Spring.** Os cenários rodam contra os casos de uso com
adaptadores em memória: são rápidos e provam que a aplicação não depende do
framework. O Cucumber 8 é chamado pela linha de comando dentro de um teste JUnit,
porque o motor JUnit Platform do Cucumber 8 é compilado para o JUnit 6.1, e o
Spring Boot 4.1.1 traz o 6.0.3.

## Desenho da fase 3: aplicação e adaptadores

### Portas

| Porta | Camada | Métodos | Implementação |
|---|---|---|---|
| `Requisicoes` | domínio | `salvar`, `porId`, `porIdParaReserva` (com bloqueio), `doSolicitante` | `RequisicoesJpa` |
| `Bolsas` | domínio | `todas`, `existe`, `salvar`, `candidatasPara(componente, hoje)`, `paraReserva(codigos)` (com bloqueio, na ordem do código) | `BolsasJpa` |
| `Solicitantes` | aplicação | `existe(id)` | `SolicitantesJpa` (usa o `UserRepository`) |
| `Transacoes` | aplicação | `executar(trabalho)`, `consultar(trabalho)` (só leitura) | `TransacoesSpring` (`TransactionTemplate`) |
| `PublicadorDeEventos` | aplicação | `publicar(evento)` | `PublicadorDeEventosSpring` (`ApplicationEventPublisher`) |

### Casos de uso

| Caso de uso | Entrada → saída | Regras, na ordem em que são conferidas |
|---|---|---|
| `CadastrarRequisicao` | `NovaRequisicao` → `RequisicaoResposta` | Solicitante existe (404 "Usuário não encontrado"); invariantes da `Requisicao` (400) |
| `ConsultarRequisicoes` | id → `RequisicaoResposta`; solicitante → lista | Requisição existe (404 "Requisição não encontrada") |
| `ProporAlocacao` | id → `PropostaAlocacao` | Existe (404); pendente (409 "Requisição já alocada"); `SelecaoFefo` e faltantes |
| `ConfirmarReserva` | id + `ConfirmacaoReserva` → `RequisicaoResposta` | Bloqueia a requisição (404); pendente (409); códigos distintos na quantidade (400); bloqueia as bolsas na ordem do código (404 "Bolsa não encontrada"); `Requisicao.alocar` (409 se inelegível); publica `ReservaConfirmada` |
| `CadastrarBolsa` | `NovaBolsa` → `BolsaResposta` | Validade não está no passado (400); código único (400 "Já existe uma bolsa cadastrada com o código X") |
| `ConsultarEstoque` | — → lista de `BolsaResposta` | Calcula vencida e disponível com a data de hoje |

A ordem das conferências é a mesma do `AlocacaoService` atual, para que cada erro
continue saindo com o mesmo código HTTP e a mesma mensagem.

### Adaptadores

- **Web**: `AlocacaoController` e `EstoqueController` recebem DTOs com Bean
  Validation (`NovaRequisicaoRequest`, `ConfirmacaoReservaRequest`, `NovaBolsaRequest`),
  com os mesmos campos JSON de hoje, e os convertem em comandos da aplicação. Um
  `@RestControllerAdvice` restrito aos dois controllers traduz 400, 404 e 409.
- **Telas**: o `TelasController` chama os casos de uso e converte as exceções do
  domínio em mensagens na tela, ou em 404 quando a requisição não existe.
- **Persistência**: os repositórios Spring Data vão para `adaptadores/persistencia`,
  ao lado das implementações das portas.
- **Infraestrutura**: `AlocacaoConfig` cria os casos de uso como beans.

### Efeitos colaterais planejados

- As anotações de Bean Validation saem da `BolsaHemoComponente` e vão para o
  `NovaBolsaRequest` (corrige o bug latente da decisão D3). Os construtores sem
  argumentos das entidades ficam `protected`, só para o JPA.
- O evento `ReservaConfirmada` continua sendo tratado na mesma transação: a
  publicação acontece dentro de `Transacoes.executar`, então, se a abertura da
  remessa falhar, a reserva inteira é desfeita.

### Testes que mudam

| Teste antigo | Destino |
|---|---|
| `CompatibilidadeServiceTests`, `CompatibilidadeMatrizTests` | Cobertos por `CompatibilidadeTest` (mesmas 192 combinações e mesmos exemplos); saem junto com o `CompatibilidadeService` |
| `EstoqueServiceTests` | Viram testes do caso de uso `CadastrarBolsa`, com repositório em memória |
| Testes de integração que usavam `AlocacaoService` | Passam a chamar os casos de uso; as asserções não mudam |

## Estratégia de testes

| Nível | O que prova | Onde |
|---|---|---|
| Unidade (TDD) | Regras do domínio | `alocacao/dominio` |
| Aplicação | Casos de uso com portas em memória | `alocacao/aplicacao` |
| BDD | Histórias da spec em Gherkin | `features/*.feature` |
| Integração | Contrato HTTP, telas, transação e bloqueio | testes existentes com MockMvc |
| Arquitetura | Regra de dependência entre camadas | `arquitetura` |

## Próximos passos (depois de 01/12)

1. Migrar Monitoramento e Rota para a mesma estrutura.
2. Separar entidades JPA do domínio (Clean Architecture estrita) e fazer a `Remessa`
   referenciar a requisição pelo ID, bloqueando bolsas por evento de domínio.
3. Trocar `ddl-auto=update` por migrações versionadas (Flyway).
4. Rodar os testes de integração contra PostgreSQL real (Testcontainers).
5. Deploy contínuo da imagem publicada no GHCR.
