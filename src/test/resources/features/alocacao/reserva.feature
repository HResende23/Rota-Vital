# language: pt
Funcionalidade: Reserva de bolsas
  Como operador do hemocentro
  Quero confirmar a reserva das bolsas escolhidas
  Para que elas saiam do estoque disponível e a remessa seja monitorada

  A reserva é tudo ou nada: se uma bolsa do lote não serve, nenhuma é reservada.

  Contexto:
    Dado que hoje é 01/12/2026
    E o estoque tem as bolsas:
      | código | componente           | tipo | validade   | situação   |
      | B101   | CONCENTRADO_HEMACIAS | O−   | 06/12/2026 | DISPONIVEL |
      | B102   | CONCENTRADO_HEMACIAS | A+   | 08/12/2026 | DISPONIVEL |
      | B201   | CONCENTRADO_HEMACIAS | B+   | 06/12/2026 | DISPONIVEL |
      | B301   | CONCENTRADO_HEMACIAS | A+   | 30/11/2026 | DISPONIVEL |

  Cenário: Reserva com bolsas elegíveis aloca a requisição
    Dado que o Hospital Aurora pediu 2 bolsas de CONCENTRADO_HEMACIAS para um paciente A+
    Quando o operador confirma a reserva das bolsas "B101, B102"
    Então a requisição fica ALOCADA
    E as bolsas "B101, B102" ficam RESERVADA
    E o monitoramento é avisado da reserva

  Cenário: Bolsa incompatível é recusada e nada muda
    Dado que o Hospital Aurora pediu 2 bolsas de CONCENTRADO_HEMACIAS para um paciente A+
    Quando o operador confirma a reserva das bolsas "B102, B201"
    Então o pedido é recusado por regra de negócio: "A bolsa B201 não está mais elegível; consulte nova proposta"
    E a requisição continua PENDENTE_ALOCACAO
    E as bolsas "B102, B201" continuam DISPONIVEL
    E o monitoramento não é avisado

  Cenário: Bolsa vencida na data da reserva é recusada
    Dado que o Hospital Aurora pediu 1 bolsa de CONCENTRADO_HEMACIAS para um paciente A+
    Quando o operador confirma a reserva da bolsa "B301"
    Então o pedido é recusado por regra de negócio: "A bolsa B301 não está mais elegível; consulte nova proposta"
    E a requisição continua PENDENTE_ALOCACAO
    E a bolsa "B301" continua DISPONIVEL

  Cenário: Requisição já alocada não aceita nova reserva
    Dado que o Hospital Aurora pediu 1 bolsa de CONCENTRADO_HEMACIAS para um paciente A+
    E a reserva da bolsa "B102" já foi confirmada
    Quando o operador confirma a reserva da bolsa "B101"
    Então o pedido é recusado por regra de negócio: "Requisição já alocada"
    E a requisição continua ALOCADA
    E a bolsa "B101" continua DISPONIVEL
    E o monitoramento não é avisado

  Cenário: Códigos repetidos são recusados como dado inválido
    Dado que o Hospital Aurora pediu 2 bolsas de CONCENTRADO_HEMACIAS para um paciente A+
    Quando o operador confirma a reserva das bolsas "B101, B101"
    Então o pedido é recusado por dado inválido: "Informe bolsas distintas na quantidade solicitada"
    E a requisição continua PENDENTE_ALOCACAO
    E a bolsa "B101" continua DISPONIVEL
