# language: pt
Funcionalidade: Compatibilidade entre doador e receptor
  Como operador do hemocentro
  Quero que a proposta só traga bolsas compatíveis com o paciente
  Para não reservar sangue que não pode ser transfundido

  Regra didática do protótipo, sem validação clínica. Cada componente tem a sua
  regra de compatibilidade (padrão Strategy no domínio).

  Contexto:
    Dado que hoje é 01/12/2026

  Esquema do Cenário: Hemácias seguem o grupo ABO e o fator Rh
    Dado que o estoque tem a bolsa "D1" de CONCENTRADO_HEMACIAS <doador> válida até 10/12/2026
    E o Hospital Aurora pediu 1 bolsa de CONCENTRADO_HEMACIAS para um paciente <receptor>
    Quando o operador pede a proposta de alocação
    Então a bolsa "D1" <resultado> na proposta

    Exemplos: O doa para todos e AB recebe de todos
      | doador | receptor | resultado |
      | O−     | AB+      | aparece   |
      | O−     | A+       | aparece   |
      | A−     | AB+      | aparece   |
      | A+     | A+       | aparece   |

    Exemplos: grupo ou fator Rh incompatível
      | doador | receptor | resultado   |
      | O+     | A−       | não aparece |
      | B+     | A+       | não aparece |
      | AB+    | O+       | não aparece |

  Esquema do Cenário: Plasma e plaquetas exigem tipo idêntico
    Dado que o estoque tem a bolsa "D1" de <componente> <doador> válida até 10/12/2026
    E o Hospital Aurora pediu 1 bolsa de <componente> para um paciente <receptor>
    Quando o operador pede a proposta de alocação
    Então a bolsa "D1" <resultado> na proposta

    Exemplos:
      | componente | doador | receptor | resultado   |
      | PLASMA     | A+     | A+       | aparece     |
      | PLASMA     | O−     | A+       | não aparece |
      | PLAQUETAS  | A+     | A+       | aparece     |
      | PLAQUETAS  | O−     | A+       | não aparece |
