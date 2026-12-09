# Constituição do Rota Vital

Princípios que valem para toda mudança no projeto. A especificação, o plano e as
tarefas de cada funcionalidade (pasta `specs/`) são conferidos contra eles antes de
qualquer código ser escrito. Este é o fluxo de Spec-Driven Development (SDD) adotado
na entrega final: especificar, planejar, quebrar em tarefas e só então implementar,
inclusive quando a implementação é feita com apoio de IA.

## I. O domínio manda

As regras de negócio moram nas entidades, nos objetos de valor e nos serviços de
domínio, escritas na linguagem do hemocentro (requisição, bolsa, reserva, validade,
compatibilidade, remessa). Services de aplicação orquestram; não decidem regra.
Entidade que só tem getters e setters é sinal de regra no lugar errado.

## II. A dependência aponta para dentro

Camadas de fora dependem das de dentro, nunca o contrário:
`adaptadores` → `aplicacao` → `dominio`.

- O domínio não conhece Spring, HTTP nem Spring Data. Como concessão pragmática,
  as entidades mantêm as anotações JPA e de Bean Validation (decisão registrada no
  plano da 001).
- A aplicação não conhece Spring nem HTTP: casos de uso dependem só de portas
  (interfaces) e do domínio.
- Os testes do ArchUnit verificam esta regra na esteira.

## III. Teste antes do código

Todo comportamento novo nasce de um teste que falha (TDD: vermelho, verde,
refatoração), e o histórico do Git mostra os três passos. Comportamento observável
pelo usuário também ganha cenário em Gherkin (BDD), escrito a partir dos critérios
de aceitação da especificação.

## IV. A esteira é a porta de entrada

Nada entra na `main` sem passar pela esteira de CI: build, testes (JUnit, Cucumber,
ArchUnit) e cobertura medida pelo JaCoCo, com limite mínimo que só pode subir.
A imagem Docker é gerada pela esteira, não na máquina de ninguém.

## V. Mudança segura e incremental

Refatoração não muda contrato: endpoints, telas, códigos HTTP e tabelas continuam
iguais, e os testes de integração existentes provam isso. Cada módulo migra para a
nova arquitetura de uma vez, começando pela Alocação.

## Governança

Mudanças nesta constituição exigem registro no plano da funcionalidade que as
motivou. Versão 1.0.0 — 30/11/2026.
