# Máquina de estados da Alocação e cenários BDD

**Funcionalidade**: `001-alocacao-dominio-rico` · **Spec**: [spec.md](spec.md) · **Plano**: [plan.md](plan.md)

Cada cenário do Cucumber simula a requisição de um hospital do começo ao fim e
percorre um caminho nesta máquina: monta o estoque, cria a requisição, pede a
proposta, tenta reservar e confere em que estado a requisição e as bolsas
terminaram. Os cenários rodam contra os casos de uso, com repositórios em memória e
um relógio fixo, então a "data de hoje" é sempre a mesma em qualquer máquina.

Este documento vem antes dos arquivos `.feature`: primeiro a máquina, depois os
cenários que a exercitam (Spec-Driven Development).

## 1. Requisição

```mermaid
stateDiagram-v2
    direction LR
    [*] --> Recusada: cadastrar com dados inválidos
    [*] --> PENDENTE_ALOCACAO: cadastrar com dados válidos
    PENDENTE_ALOCACAO --> PENDENTE_ALOCACAO: propor (só consulta)
    PENDENTE_ALOCACAO --> PENDENTE_ALOCACAO: reservar com bolsa inelegível (recusada)
    PENDENTE_ALOCACAO --> ALOCADA: reservar com bolsas elegíveis
    ALOCADA --> ALOCADA: reservar de novo (recusada)
    Recusada --> [*]
```

| Estado | Significado | Gravado no banco? |
|---|---|---|
| `Recusada` | Os dados não respeitam as invariantes; a requisição nem chega a existir. | Não |
| `PENDENTE_ALOCACAO` | Requisição válida, aguardando bolsas. | Sim |
| `ALOCADA` | Bolsas reservadas; o monitoramento abre a remessa na mesma transação. | Sim |

| Transição | Guarda (condição) | Efeito |
|---|---|---|
| cadastrar | Solicitante existe; hospital com 1 a 200 caracteres; componente e tipo informados; quantidade de 1 a 1000 | Nasce `PENDENTE_ALOCACAO`, sem bolsas |
| propor | Requisição `PENDENTE_ALOCACAO` | Nenhum: devolve as bolsas elegíveis que vencem primeiro e as faltantes |
| reservar | Requisição `PENDENTE_ALOCACAO`; exatamente a quantidade pedida; códigos distintos; **todas** as bolsas elegíveis | Vai para `ALOCADA`, reserva as bolsas e publica `ReservaConfirmada` |
| reservar (recusada) | Qualquer guarda acima falha | Nada muda: nem a requisição, nem bolsa alguma (tudo ou nada) |

## 2. Bolsa

```mermaid
stateDiagram-v2
    direction LR
    [*] --> DISPONIVEL: cadastrar no estoque (validade a partir de hoje)
    DISPONIVEL --> RESERVADA: reservar (elegível na data)
    DISPONIVEL --> INDISPONIVEL: bloquear
    RESERVADA --> INDISPONIVEL: bloquear (alerta térmico da remessa)
```

**Vencida não é um estado.** É uma condição calculada pela data: uma bolsa está
vencida quando a validade é anterior a hoje. Uma bolsa que vence hoje ainda vale
hoje. Por isso o bloqueio funciona até para bolsa vencida, e a reserva nunca.
Até a correção da decisão D3 isso falhava: a validação da entidade impedia o
bloqueio. O teste `alertaBloqueiaInclusiveBolsaQueVenceuDuranteOTransporte`
garante esse caminho.

**Elegível** é a guarda da reserva: mesmo componente da requisição, tipo compatível
pela regra do componente, situação `DISPONIVEL` e não vencida na data.

## 3. Compatibilidade (guarda da elegibilidade)

| Componente | Regra |
|---|---|
| Concentrado de hemácias | Grupo ABO: O doa para todos, AB recebe de todos, mesmo grupo é compatível. Fator Rh: negativo doa para os dois, positivo só para positivo. |
| Plasma e plaquetas | Só o tipo idêntico (escopo didático do protótipo). |

## 4. Cenários BDD: cada caminho da máquina

| # | Cenário (Gherkin) | Caminho na máquina | Arquivo |
|---|---|---|---|
| 1 | Requisição válida nasce pendente | `[*]` → `PENDENTE_ALOCACAO` | `requisicao.feature` |
| 2 | Quantidade fora de 1 a 1000 é recusada (exemplos: 0 e 1001) | `[*]` → `Recusada` | `requisicao.feature` |
| 3 | Hospital em branco é recusado | `[*]` → `Recusada` | `requisicao.feature` |
| 4 | Solicitante inexistente é recusado | `[*]` → `Recusada` | `requisicao.feature` |
| 5 | A proposta escolhe as bolsas que vencem primeiro | `PENDENTE_ALOCACAO` → `PENDENTE_ALOCACAO` | `proposta.feature` |
| 6 | A proposta ignora bolsas inelegíveis | `PENDENTE_ALOCACAO` → `PENDENTE_ALOCACAO` | `proposta.feature` |
| 7 | Estoque insuficiente informa as faltantes | `PENDENTE_ALOCACAO` → `PENDENTE_ALOCACAO` | `proposta.feature` |
| 8 | Reserva com bolsas elegíveis aloca a requisição | `PENDENTE_ALOCACAO` → `ALOCADA`; bolsas `DISPONIVEL` → `RESERVADA` | `reserva.feature` |
| 9 | Bolsa incompatível é recusada e nada muda | `PENDENTE_ALOCACAO` → `PENDENTE_ALOCACAO` | `reserva.feature` |
| 10 | Bolsa vencida na data da reserva é recusada | `PENDENTE_ALOCACAO` → `PENDENTE_ALOCACAO` | `reserva.feature` |
| 11 | Requisição já alocada não aceita nova reserva | `ALOCADA` → `ALOCADA` | `reserva.feature` |
| 12 | Códigos repetidos são recusados como dado inválido | `PENDENTE_ALOCACAO` → `PENDENTE_ALOCACAO` | `reserva.feature` |
| 13 | Compatibilidade de hemácias por grupo e Rh (esquema com exemplos) | guarda da elegibilidade | `compatibilidade.feature` |
| 14 | Plasma e plaquetas exigem tipo idêntico | guarda da elegibilidade | `compatibilidade.feature` |

## 5. Como cada cenário simula uma requisição

Os cenários estão em `src/test/resources/features/alocacao/` e rodam no `mvn verify`
pelo `CenariosBddTest`. Os 14 caminhos viram 24 execuções, porque os esquemas têm
vários exemplos. O relatório sai em `target/cucumber/alocacao.html`.

- **Dado** monta o mundo: a data de hoje no relógio fixo, as bolsas do estoque e o
  hospital solicitante.
- **Quando** executa um caso de uso, como faria a tela ou a API: cadastrar a
  requisição, pedir a proposta ou confirmar a reserva.
- **Então** confere o estado final da requisição e de cada bolsa, a mensagem de
  recusa e se o evento `ReservaConfirmada` foi publicado.

Exemplo do cenário 8:

```gherkin
# language: pt
Funcionalidade: Reserva de bolsas

  Cenário: Reserva com bolsas elegíveis aloca a requisição
    Dado que hoje é 01/12/2026
    E o estoque tem as bolsas:
      | código | componente           | tipo | validade   | situação   |
      | B101   | CONCENTRADO_HEMACIAS | O−   | 06/12/2026 | DISPONIVEL |
      | B102   | CONCENTRADO_HEMACIAS | A+   | 08/12/2026 | DISPONIVEL |
    E o Hospital Aurora pediu 2 bolsas de CONCENTRADO_HEMACIAS para um paciente A+
    Quando o operador confirma a reserva das bolsas "B101, B102"
    Então a requisição fica ALOCADA
    E as bolsas "B101, B102" ficam RESERVADA
    E o monitoramento é avisado da reserva
```
