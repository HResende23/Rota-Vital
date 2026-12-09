# language: pt
Funcionalidade: Proposta de alocação
  Como operador do hemocentro
  Quero uma proposta com as bolsas que vencem primeiro
  Para usar o estoque antes que ele se perca

  A proposta segue FEFO (primeiro a vencer, primeiro a sair) e não reserva nada:
  é só uma sugestão para o operador confirmar.

  Contexto:
    Dado que hoje é 01/12/2026

  Cenário: A proposta escolhe as bolsas que vencem primeiro
    Dado que o estoque tem as bolsas:
      | código | componente           | tipo | validade   | situação   |
      | B103   | CONCENTRADO_HEMACIAS | A+   | 10/12/2026 | DISPONIVEL |
      | B102   | CONCENTRADO_HEMACIAS | A+   | 03/12/2026 | DISPONIVEL |
      | B101   | CONCENTRADO_HEMACIAS | O−   | 02/12/2026 | DISPONIVEL |
    E o Hospital Aurora pediu 2 bolsas de CONCENTRADO_HEMACIAS para um paciente A+
    Quando o operador pede a proposta de alocação
    Então a proposta traz as bolsas "B101, B102"
    E a proposta informa 0 faltantes
    E as bolsas "B101, B102, B103" continuam DISPONIVEL

  Cenário: A proposta ignora bolsas inelegíveis
    Dado que o estoque tem as bolsas:
      | código       | componente           | tipo | validade   | situação     |
      | VENCIDA      | CONCENTRADO_HEMACIAS | A+   | 30/11/2026 | DISPONIVEL   |
      | RESERVADA    | CONCENTRADO_HEMACIAS | A+   | 02/12/2026 | RESERVADA    |
      | BLOQUEADA    | CONCENTRADO_HEMACIAS | A+   | 02/12/2026 | INDISPONIVEL |
      | INCOMPATIVEL | CONCENTRADO_HEMACIAS | B+   | 02/12/2026 | DISPONIVEL   |
      | PLASMA       | PLASMA               | A+   | 02/12/2026 | DISPONIVEL   |
      | VENCE-HOJE   | CONCENTRADO_HEMACIAS | A+   | 01/12/2026 | DISPONIVEL   |
    E o Hospital Aurora pediu 1 bolsa de CONCENTRADO_HEMACIAS para um paciente A+
    Quando o operador pede a proposta de alocação
    Então a proposta traz a bolsa "VENCE-HOJE"

  Cenário: Estoque insuficiente informa as faltantes
    Dado que o estoque tem as bolsas:
      | código | componente | tipo | validade   | situação   |
      | P1     | PLASMA     | O−   | 05/12/2026 | DISPONIVEL |
    E o Hospital Aurora pediu 3 bolsas de PLASMA para um paciente O−
    Quando o operador pede a proposta de alocação
    Então a proposta traz a bolsa "P1"
    E a proposta informa 2 faltantes
