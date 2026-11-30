# Especificação: Alocação com domínio rico e Clean Architecture

**Funcionalidade**: `001-alocacao-dominio-rico`
**Branch**: `001-alocacao-dominio-rico`, que entra na `main` por pull request
**Criada em**: 30/11/2026
**Status**: Implementada em 30/11/2026, com a questão QA-001 em aberto · **Máquina de estados**: [maquina-de-estados.md](maquina-de-estados.md)
**Origem**: comentários do professor para a entrega final — levar DDD a sério e
eliminar entidades anêmicas, organizar o sistema em camadas com Clean Architecture,
planejar a refatoração, aplicar TDD e BDD, usar SDD e manter uma esteira de CI/CD.

## Contexto

A Alocação recebe a requisição de um hospital, propõe bolsas do estoque e reserva
as escolhidas. Hoje as regras dessa etapa estão espalhadas: os limites da requisição
só existem no DTO da API, a elegibilidade das bolsas e a seleção pela validade
moram no `AlocacaoService`, e a compatibilidade sanguínea é um service que compara
pedaços do nome do enum. A `Requisicao` só sabe mudar o próprio status.

Esta funcionalidade traz essas regras para o domínio e reorganiza o módulo em
camadas, sem mudar o que o usuário vê.

## Linguagem do domínio

| Termo | Significado |
|---|---|
| Requisição | Pedido de um hospital: componente, tipo sanguíneo do paciente e quantidade de bolsas. |
| Bolsa | Unidade de hemocomponente no estoque, identificada por um código. |
| Componente | Concentrado de hemácias, plasma ou plaquetas. |
| Tipo sanguíneo | Grupo ABO (O, A, B, AB) mais fator Rh (positivo ou negativo). |
| Compatibilidade | Se a bolsa de um doador pode ser usada no paciente. A regra depende do componente. |
| Bolsa elegível | Do mesmo componente, compatível, disponível e dentro da validade na data de hoje. |
| Proposta | Bolsas elegíveis sugeridas para a requisição, das que vencem primeiro para as que vencem depois (FEFO). |
| Reserva | Confirmação das bolsas escolhidas. Tudo ou nada. |

## Histórias e cenários

### História 1 — Proposta pelas bolsas que vencem primeiro (P1)

Como operador do hemocentro, quero que o sistema proponha as bolsas certas para
uma requisição, para atender o hospital sem desperdiçar estoque.

**Teste independente**: criar bolsas com validades diferentes e pedir a proposta.

1. **Dado** uma requisição de 2 bolsas de hemácias A+ e três bolsas compatíveis que
   vencem em 20, 5 e 7 dias, **quando** o operador pede a proposta, **então** a
   proposta traz as bolsas que vencem em 5 e 7 dias, nessa ordem.
2. **Dado** uma requisição de 3 bolsas e só 1 bolsa elegível, **quando** o operador
   pede a proposta, **então** ela traz 1 bolsa e informa 2 faltantes.
3. **Dado** uma bolsa vencida, reservada, bloqueada, de outro componente ou
   incompatível, **quando** o operador pede a proposta, **então** essa bolsa não aparece.

### História 2 — Reserva só com bolsas elegíveis (P1)

Como operador, quero confirmar a reserva só com bolsas elegíveis, para que nenhuma
bolsa incompatível, vencida ou já reservada seja enviada ao hospital.

1. **Dado** uma requisição pendente de 2 bolsas e 2 bolsas elegíveis, **quando** o
   operador confirma a reserva, **então** as 2 bolsas ficam reservadas, a requisição
   fica alocada e o monitoramento é avisado.
2. **Dado** uma requisição de hemácias A+ e uma bolsa B+, **quando** o operador tenta
   reservá-la, **então** a reserva é recusada e nenhuma bolsa muda de situação.
3. **Dado** uma requisição já alocada, **quando** o operador tenta reservar de novo,
   **então** a reserva é recusada.
4. **Dado** códigos repetidos ou em quantidade diferente da pedida, **quando** o
   operador confirma, **então** a reserva é recusada como dado inválido.

### História 3 — Requisição sempre válida (P2)

Como operador, quero que a requisição recuse dados inválidos na origem, para que ela
nunca exista em estado inválido, venha o pedido da tela, da API ou de outro código.

1. **Dado** uma quantidade fora de 1 a 1000, um hospital em branco ou com mais de 200
   caracteres, ou um componente ausente, **quando** a requisição é criada, **então**
   ela é recusada.
2. **Dado** um solicitante que não existe, **quando** a requisição é cadastrada,
   **então** o sistema responde que o usuário não foi encontrado.

### História 4 — Compatibilidade extensível por componente (P2)

Como mantenedor, quero incluir a regra de um novo componente sem alterar as regras
existentes.

1. **Dado** hemácias, **quando** a compatibilidade é avaliada, **então** vale a regra
   ABO/Rh: doador O doa para todos; receptor AB recebe de todos; mesmo grupo é
   compatível; doador Rh negativo doa para positivo e negativo; doador Rh positivo
   só doa para positivo.
2. **Dado** plasma ou plaquetas, **quando** a compatibilidade é avaliada, **então**
   só o tipo idêntico é compatível (escopo didático do protótipo).

### Casos de borda

- A data de hoje vem do relógio da aplicação, não do sistema operacional, para que
  testes de validade sejam determinísticos.
- Uma bolsa que vence hoje ainda é elegível hoje.
- A reserva valida o lote inteiro antes de mudar qualquer bolsa.
- Duas reservas simultâneas da mesma bolsa: só uma vence (bloqueio pessimista,
  requisição primeiro e bolsas na ordem do código).
- Uma bolsa que vence com a remessa a caminho ainda precisa ser bloqueada pelo
  alerta térmico. "Não aceitar bolsa vencida" vale para o cadastro, não para as
  mudanças de situação de uma bolsa que já está no estoque.

## Questões em aberto

- **QA-001 — Preservar o doador universal.** A proposta segue FEFO puro entre as
  bolsas compatíveis: se uma bolsa O− vence antes de uma A+, ela é proposta para um
  paciente A+. Em hemocentros reais, costuma-se preferir o tipo idêntico e guardar o
  O− para quem só pode receber O−. Mudar isso altera o comportamento atual (e um
  teste de integração que o confirma), então fica registrado para decisão do
  professor e do grupo. Se aprovado, a mudança fica isolada na `SelecaoFefo`: ordenar
  primeiro por "tipo idêntico", depois pela validade.

## Requisitos funcionais

- **RF-001**: A requisição DEVE validar, ao ser criada, solicitante, hospital (1 a
  200 caracteres), componente, tipo sanguíneo e quantidade (1 a 1000).
- **RF-002**: A requisição DEVE guardar o solicitante pelo identificador, sem
  depender da entidade de usuário (referência entre agregados por identidade).
- **RF-003**: A requisição DEVE aceitar alocação uma única vez, com exatamente a
  quantidade pedida de bolsas distintas e elegíveis, e recusar o lote inteiro se
  qualquer bolsa for inelegível.
- **RF-004**: A bolsa DEVE responder se está vencida e se está disponível em uma
  data informada.
- **RF-005**: O tipo sanguíneo DEVE expor grupo ABO e fator Rh como conceitos do
  domínio.
- **RF-006**: A compatibilidade DEVE ser uma estratégia escolhida pelo componente.
- **RF-007**: A seleção da proposta DEVE ordenar por validade e depois por código e
  limitar à quantidade pedida.
- **RF-008**: Os casos de uso NÃO DEVEM lançar exceções HTTP; o adaptador web traduz
  as exceções do domínio em 400, 404 e 409, como hoje.
- **RF-009**: Endpoints, telas, códigos HTTP e tabelas NÃO DEVEM mudar.
- **RF-010**: Confirmar a reserva DEVE publicar o evento `ReservaConfirmada` na mesma
  transação, para o monitoramento abrir a remessa.

## Entidades-chave

- **Requisicao** (raiz de agregado): solicitante, hospital, componente, tipo
  sanguíneo, quantidade, situação e bolsas reservadas.
- **BolsaHemoComponente** (entidade): código, componente, tipo sanguíneo, validade e
  situação.
- **TipoSanguineo** (objeto de valor): grupo ABO e fator Rh.
- **RegraDeCompatibilidade** (estratégia): uma por componente.
- **SelecaoFefo** (serviço de domínio): escolhe as bolsas da proposta.
- **ReservaConfirmada** (evento de domínio).

## Critérios de sucesso

- **CS-001**: Todos os testes que existiam antes continuam passando.
  *Nota da fase 3:* três classes testavam serviços que foram removidos
  (`CompatibilidadeService` e `EstoqueService`). Os casos delas continuam
  verificados em `CompatibilidadeTest` e `CadastrarBolsaTest`; ver o plano.
- **CS-002**: As camadas `dominio` e `aplicacao` da Alocação têm pelo menos 90% de
  cobertura de linhas.
- **CS-003**: O ArchUnit não encontra nenhuma dependência do domínio ou da aplicação
  para Spring, HTTP ou Spring Data.
- **CS-004**: Os cenários BDD das histórias 1 a 4 rodam na esteira e passam.

### Resultado

| Critério | Resultado |
|---|---|
| CS-001 | 396 testes verdes; os casos dos três testes de serviços removidos continuam verificados (nota acima) |
| CS-002 | 100% das linhas em `alocacao.dominio` e em `alocacao.aplicacao`; o mínimo de 90% está no `jacoco:check` |
| CS-003 | As 4 regras de `CamadasDaAlocacaoTest` passam e falham quando uma violação é plantada |
| CS-004 | 24 cenários verdes no `mvn verify`; a esteira confirma no pull request |
