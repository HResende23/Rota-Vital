# Tarefas: Alocação com domínio rico e Clean Architecture

**Entrada**: [spec.md](spec.md) e [plan.md](plan.md)

Formato: `[ID] [História] Descrição`. Em cada tarefa marcada **TESTE**, o teste é
escrito e falha antes do código. O histórico do Git segue a ordem teste → código →
refatoração.

## Fase 1 — Esteira e medição

- [ ] T001 Adicionar JaCoCo, Cucumber e ArchUnit ao `pom.xml`
- [ ] T002 Medir a cobertura antes da refatoração
- [ ] T003 Criar a esteira de CI/CD no GitHub Actions

## Fase 2 — Domínio (TDD)

- [ ] T004 [H4] **TESTE** Tipo sanguíneo expõe grupo ABO e fator Rh
- [ ] T005 [H4] Implementar `GrupoAbo`, `FatorRh` e enriquecer `TipoSanguineo`
- [ ] T006 [H4] **TESTE** Compatibilidade por componente: matriz de hemácias e tipo idêntico
- [ ] T007 [H4] Implementar `RegraDeCompatibilidade` e as duas estratégias, escolhidas pelo `TipoComponente`
- [ ] T008 [H1] **TESTE** Bolsa vencida e disponível em uma data informada
- [ ] T009 [H1] Implementar `estaVencidaEm` e `estaDisponivelEm`, com invariantes no construtor da bolsa
- [ ] T010 [H3] **TESTE** Requisição recusa dados inválidos na criação
- [ ] T011 [H3] Implementar as invariantes da `Requisicao` e a referência ao solicitante por ID
- [ ] T012 [H2] **TESTE** `alocar` recusa lote com bolsa inelegível, repetida ou em quantidade errada
- [ ] T013 [H2] Implementar a elegibilidade dentro da `Requisicao`
- [ ] T014 [H1] **TESTE** Seleção FEFO ordena por validade e código e limita à quantidade
- [ ] T015 [H1] Implementar o serviço de domínio `SelecaoFefo`

## Fase 3 — Aplicação e adaptadores

- [ ] T016 [H1–H3] **TESTE** Casos de uso com repositórios em memória
- [ ] T017 Implementar os casos de uso e as portas (`Requisicoes`, `Bolsas`, `Solicitantes`, `Transacoes`, `PublicadorDeEventos`)
- [ ] T018 Mover os repositórios Spring Data para `adaptadores/persistencia` e implementar as portas
- [ ] T019 Mover os controllers REST para `adaptadores/web`, com DTOs de entrada e `TratamentoDeErros`
- [ ] T020 Ligar os casos de uso nas telas (`TelasController`) e no monitoramento
- [ ] T021 Declarar os beans em `AlocacaoConfig` e remover `AlocacaoService`, `EstoqueService` e `CompatibilidadeService`

## Fase 4 — BDD, arquitetura e entrega

- [ ] T022 [H1–H4] Cenários Gherkin em português e passos do Cucumber
- [ ] T023 Regras do ArchUnit para as camadas da Alocação
- [ ] T024 Rodar todos os testes antigos e novos
- [ ] T025 Medir a cobertura depois e fixar o limite mínimo na esteira
- [ ] T026 Documentar a entrega e atualizar o README

## Dependências

Fase 1 antes de tudo. No domínio, cada **TESTE** vem antes da sua implementação.
A Fase 3 depende do domínio pronto, e a Fase 4 depende da Fase 3.
