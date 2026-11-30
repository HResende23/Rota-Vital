# language: pt
Funcionalidade: Requisição de bolsas
  Como hospital solicitante
  Quero pedir bolsas de um hemocomponente para um paciente
  Para que o hemocentro separe as bolsas certas

  A requisição nasce válida ou não nasce: quem confere é o domínio.

  Contexto:
    Dado que hoje é 01/12/2026
    E o Hospital Aurora está cadastrado como solicitante

  Cenário: Requisição válida nasce pendente
    Quando o Hospital Aurora pede 2 bolsas de CONCENTRADO_HEMACIAS para um paciente A+
    Então a requisição fica PENDENTE_ALOCACAO
    E a requisição ainda não tem bolsas

  Esquema do Cenário: Quantidade fora de 1 a 1000 é recusada
    Quando o Hospital Aurora pede <quantidade> bolsas de PLASMA para um paciente O−
    Então o pedido é recusado por dado inválido: "A quantidade deve estar entre 1 e 1000"
    E nenhuma requisição é registrada

    Exemplos:
      | quantidade |
      | 0          |
      | 1001       |

  Cenário: Hospital em branco é recusado
    Quando chega uma requisição do Hospital Aurora com o nome do hospital em branco
    Então o pedido é recusado por dado inválido: "O hospital é obrigatório"
    E nenhuma requisição é registrada

  Cenário: Solicitante sem cadastro é recusado
    Quando o Hospital Fantasma pede 1 bolsa de PLASMA para um paciente O−
    Então o pedido é recusado por recurso inexistente: "Usuário não encontrado"
    E nenhuma requisição é registrada
