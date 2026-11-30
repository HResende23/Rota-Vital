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
src/test/resources/features/alocacao/    cenários Gherkin em português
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

**D9. Integração por pull request.** O trabalho é feito na branch
`001-alocacao-dominio-rico`, com o mesmo nome da spec (convenção do Spec Kit), e
entra na `main` por pull request. A esteira roda no PR, antes do merge, como pede o
princípio IV da constituição: nada entra na `main` sem passar por ela. O merge
preserva os commits (sem squash), porque a sequência teste → código → refatoração é a
evidência do TDD. Na `main`, a esteira publica a imagem Docker (CD). A esteira deixa de
rodar no push de outras branches, para não repetir a execução do PR.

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

### Como a fase 3 ficou

Feita nos commits `2e251e3` (adaptadores e infraestrutura), `c91be73` (API e telas
nos casos de uso), `f1fa3f2` e `d396581` (bug da D3). Pontos em que a implementação
detalhou ou ajustou o desenho:

- **Validade no cadastro.** O `NovaBolsaRequest` confere só os campos obrigatórios.
  "Não aceitar bolsa vencida" ficou apenas no `CadastrarBolsa`, com o relógio da
  aplicação. O `@FutureOrPresent` usaria o relógio do sistema e repetiria a regra em
  dois lugares. O código continua 400, e o corpo agora diz
  `{"erro": "A validade não pode estar no passado"}`.
- **Esquema do banco.** Sem `@NotNull` na entidade, o Hibernate deixaria de gerar
  `NOT NULL`. `@Column(nullable = false)` mantém as colunas como eram.
- **Respostas da API.** Estoque e proposta devolvem `BolsaResposta` em vez da
  entidade: os mesmos campos, mais `vencida` e `disponivel`.
- **Telas.** O `TelasController` fica no pacote `controller`, porque o `TelasModel`
  o atende junto com as telas de rota e monitoramento. Ele chama os mesmos casos de
  uso da API.
- **Bug da D3 confirmado.** O teste `alertaBloqueiaInclusiveBolsaQueVenceuDuranteOTransporte`
  falhou com `ConstraintViolationException ... during update time` antes da correção.
  Na prática, se uma bolsa vencesse com a remessa a caminho, a leitura que disparava o
  alerta térmico dava erro e o alerta se perdia.
- **Testes.** De 594 para 391. Saíram 204 execuções que testavam serviços removidos
  e já estavam cobertas: as 192 combinações e os 10 exemplos de compatibilidade
  (`CompatibilidadeTest`) e os 2 testes do estoque (`CadastrarBolsaTest`). Entrou 1
  teste de regressão.

## Desenho da fase 4: BDD, arquitetura e cobertura

### Cenários BDD (T022)

| Item | Escolha |
|---|---|
| Cenários | `src/test/resources/features/alocacao/`: `requisicao.feature`, `proposta.feature`, `reserva.feature` e `compatibilidade.feature`, em português (`# language: pt`), um por caminho da [máquina de estados](maquina-de-estados.md) |
| Passos | `PassosDaAlocacao`, em `br.com.rotavital.alocacao.bdd`, sobre o `CenarioDeAlocacao` (adaptadores em memória e relógio fixo) |
| Execução | `CenariosBddTest` chama o Cucumber pela linha de comando (D8) e falha se algum cenário falhar ou tiver passo sem definição |
| Relatórios | `target/cucumber/alocacao.html` e `alocacao.xml`, publicados pela esteira junto com o JaCoCo |

Vocabulário dos passos:

| Passo | O que faz |
|---|---|
| `Dado que hoje é 01/12/2026` | Fixa o relógio |
| `Dado que o estoque tem as bolsas:` + tabela | Põe as bolsas no estoque como já estariam no banco, inclusive vencidas |
| `Dado que o Hospital Aurora está cadastrado como solicitante` | Cadastra o solicitante |
| `Dado que o Hospital Aurora pediu 2 bolsas de CONCENTRADO_HEMACIAS para um paciente A+` | Cria a requisição pendente pelo caso de uso (cadastra o solicitante, se preciso) |
| `Quando o Hospital Aurora pede ...` e `Quando chega uma requisição com o nome do hospital em branco` | Executa `CadastrarRequisicao` |
| `Quando o operador pede a proposta de alocação` | Executa `ProporAlocacao` |
| `Quando o operador confirma a reserva das bolsas "B101, B102"` | Executa `ConfirmarReserva` |
| `Então a requisição fica ALOCADA` (ou `continua`) | Confere a situação da requisição |
| `Então as bolsas "B101, B102" ficam RESERVADA` (ou `continuam`) | Confere a situação de cada bolsa |
| `Então a proposta traz as bolsas "B101, B102"` | Confere as bolsas da proposta, na ordem |
| `Então o pedido é recusado por regra de negócio: "..."` | Confere o tipo de recusa (dado inválido, regra de negócio ou recurso inexistente) e a mensagem |
| `Então o monitoramento é avisado da reserva` | Confere o evento `ReservaConfirmada` |

Os passos "Quando" guardam a recusa em vez de deixar a exceção escapar, e os
"Então" conferem o resultado. Assim cada cenário lê como uma requisição que chega e
uma resposta que sai.

Resultado: 24 cenários e 136 passos verdes (`c8892cc`). Para conferir que os cenários
pegam regressão, a regra de hemácias foi trocada por "sempre compatível": 4 cenários
ficaram vermelhos (3 de compatibilidade e a reserva com bolsa incompatível).

### Regras de arquitetura (T023)

`CamadasDaAlocacaoTest`, com ArchUnit, importa só as classes de produção e confere:

1. O domínio só depende de `java..`, de `jakarta.persistence..` (concessão D1) e
   dele mesmo.
2. A aplicação só depende de `java..`, do domínio e dela mesma: nada de Spring, HTTP
   ou Spring Data.
3. A infraestrutura não é usada por nenhuma camada; os adaptadores só pela
   infraestrutura; a aplicação só pelos adaptadores e pela infraestrutura.
4. Domínio e aplicação não chamam `LocalDate.now()` sem relógio (D7).

### Cobertura mínima (T025)

Medida no fim da fase 4 (`d1df4fa`), com 396 testes JUnit, um deles rodando os 24
cenários BDD. Os CSVs do JaCoCo estão em `docs/entrega-final/`.

| Escopo | Linhas antes | Linhas depois | Ramos antes | Ramos depois |
|---|---|---|---|---|
| Projeto inteiro | 95,7% (1064/1112) | 96,0% (1209/1260) | 83,2% (361/434) | 84,7% (398/470) |
| `alocacao.dominio` | — | 100% (155/155) | — | 100% (72/72) |
| `alocacao.aplicacao` | — | 100% (101/101) | — | 95% (19/20) |

Antes da refatoração esses dois pacotes não existiam: as regras estavam espalhadas
em `model` e `service`.

O `jacoco:check` roda no `mvn verify`, então a esteira quebra se a cobertura cair:

- projeto inteiro: 95% das linhas (o valor medido, arredondado para baixo) e 83% dos
  ramos. Os ramos ficam no nível de antes da refatoração, e não no medido, para dar
  folga aos ramos do monitoramento que dependem do horário em que o teste roda (por
  exemplo, "há menos de 1 minuto" fora da faixa);
- pacotes `alocacao.dominio` e `alocacao.aplicacao`: 90% das linhas (CS-002).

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
