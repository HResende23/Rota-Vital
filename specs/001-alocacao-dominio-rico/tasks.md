# Tarefas: Alocação com domínio rico e Clean Architecture

**Entrada**: [spec.md](spec.md) e [plan.md](plan.md)

Formato: `[ID] [História] Descrição`. Em cada tarefa marcada **TESTE**, o teste é
escrito e falha antes do código. O histórico do Git segue a ordem teste → código →
refatoração.

## Fase 1 — Esteira e medição

- [x] T001 Adicionar JaCoCo, Cucumber e ArchUnit ao `pom.xml` — `93b7b23`
- [x] T002 Medir a cobertura antes da refatoração — medido no Windows: 95,7% linhas, 83,2% ramos, 340 testes ([CSV](../../docs/entrega-final/cobertura-antes.csv))
- [x] T003 Criar a esteira de CI/CD no GitHub Actions — `93b7b23`

## Fase 2 — Domínio (TDD)

- [x] T004 [H4] **TESTE** Tipo sanguíneo expõe grupo ABO e fator Rh — `b9d6993`
- [x] T005 [H4] Implementar `GrupoAbo`, `FatorRh` e enriquecer `TipoSanguineo` — `f6e6db0`
- [x] T006 [H4] **TESTE** Compatibilidade por componente: matriz de hemácias e tipo idêntico — `b9d6993`
- [x] T007 [H4] Implementar `RegraDeCompatibilidade` e as duas estratégias, escolhidas pelo `TipoComponente` — `f6e6db0 e 672a2c4`
- [x] T008 [H1] **TESTE** Bolsa vencida e disponível em uma data informada — `7019c1e`
- [x] T009 [H1] Implementar `estaVencidaEm` e `estaDisponivelEm`, com invariantes no construtor da bolsa — `80e936b`
- [x] T010 [H3] **TESTE** Requisição recusa dados inválidos na criação — `c6b4964`
- [x] T011 [H3] Implementar as invariantes da `Requisicao` e a referência ao solicitante por ID — `e46e62a`
- [x] T012 [H2] **TESTE** `alocar` recusa lote com bolsa inelegível, repetida ou em quantidade errada — `c6b4964`
- [x] T013 [H2] Implementar a elegibilidade dentro da `Requisicao` — `e46e62a`
- [x] T014 [H1] **TESTE** Seleção FEFO ordena por validade e código e limita à quantidade — `0547bcb`
- [x] T015 [H1] Implementar o serviço de domínio `SelecaoFefo` — `7b50a16 e 0b43ef1`

## Fase 3 — Aplicação e adaptadores

- [x] T016 [H1–H3] **TESTE** Casos de uso com repositórios em memória — `4cbd98e`
- [x] T017 Implementar os casos de uso e as portas (`Requisicoes`, `Bolsas`, `Solicitantes`, `Transacoes`, `PublicadorDeEventos`) — `8c39895`
- [x] T018 Mover os repositórios Spring Data para `adaptadores/persistencia` e implementar as portas — `2e251e3`
- [x] T019 Mover os controllers REST para `adaptadores/web`, com DTOs de entrada e `TratamentoDeErrosDaAlocacao` — `c91be73`
- [x] T020 Ligar os casos de uso nas telas (`TelasController`) e no monitoramento — `2e251e3 e c91be73`
- [x] T021 Declarar os beans em `AlocacaoConfig` e remover `AlocacaoService`, `EstoqueService` e `CompatibilidadeService` — `2e251e3 e c91be73`
- [x] T021b **TESTE** Bug latente da D3: o alerta térmico não conseguia bloquear bolsa vencida no transporte — `f1fa3f2` → correção `d396581`

## Fase 4 — BDD, arquitetura e entrega

- [x] T021a Documentar a máquina de estados e os cenários BDD — [maquina-de-estados.md](maquina-de-estados.md)

- [x] T022 [H1–H4] Cenários Gherkin em português e passos do Cucumber — `2897506` (vermelho) → `c8892cc` (24 cenários verdes)
- [x] T023 Regras do ArchUnit para as camadas da Alocação — `d1df4fa`
- [x] T024 Rodar todos os testes antigos e novos — 396 testes JUnit verdes em `d1df4fa` (um deles roda os 24 cenários BDD)
- [x] T025 Medir a cobertura depois e fixar o limite mínimo na esteira — `04b1321` (medição) e `3ea3c80` (limites no `pom.xml` e relatório BDD na esteira)
- [x] T026 Documentar a entrega e atualizar o README — este commit ([resumo da entrega](../../docs/entrega-final/README.md))
- [ ] T027 Abrir o pull request de `001-alocacao-dominio-rico` para a `main`, esperar a esteira verde e fazer o merge sem squash (D9)

## Dependências

Fase 1 antes de tudo. No domínio, cada **TESTE** vem antes da sua implementação.
A Fase 3 depende do domínio pronto, e a Fase 4 depende da Fase 3.

## Registro de andamento

| Etapa | Estado | Commits |
|---|---|---|
| Esteira e ferramentas (T001–T003) | Concluída | `93b7b23` |
| Documentos de SDD | Concluída | `97ba70b` |
| Domínio no pacote novo, sem mudar comportamento | Concluída | `3c1bb1b` |
| Tipo sanguíneo e compatibilidade (T004–T007) | Concluída | `b9d6993` → `f6e6db0` → `672a2c4` |
| Bolsa com regras por data (T008–T009) | Concluída | `7019c1e` → `80e936b` |
| Máquina de estados e cenários BDD | Concluída | `311c1ca` |
| Requisição com invariantes e elegibilidade (T010–T013) | Concluída | `c6b4964` → `e46e62a` |
| Seleção FEFO (T014–T015) | Concluída | `0547bcb` → `7b50a16` → `0b43ef1` |
| Desenho da fase 3 no plano | Concluída | `f3dc557` |
| Casos de uso e portas, com adaptadores em memória (T016–T017) | Concluída | `4cbd98e` → `8c39895` |
| Adaptadores, configuração, API e telas (T018–T021) | Concluída | `2e251e3` → `c91be73` |
| Bug latente da D3, provado por teste (T021b) | Concluída | `f1fa3f2` → `d396581` |
| Registro da fase 3 e desenho da fase 4 | Concluída | `2ae17c6` |
| Cenários BDD (T022) | Concluída | `2897506` → `c8892cc` |
| Registro do BDD | Concluída | `823f4a0` |
| Regras de arquitetura (T023) | Concluída | `d1df4fa` |
| Medição depois e limites de cobertura no plano (T024) | Concluída | `04b1321` |
| Cobertura mínima na esteira (T025) | Concluída | `3ea3c80` |
| Resumo da entrega e README (T026) | Concluída | `2ab4208` e `c6f9c42` |
| Integração por pull request (D9) | Concluída | este commit |
| Pull request e merge na `main` (T027) | Próxima | — |
