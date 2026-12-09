package br.com.rotavital.alocacao.aplicacao;

import br.com.rotavital.alocacao.dominio.TipoComponente;
import br.com.rotavital.alocacao.dominio.TipoSanguineo;

/** Entrada do caso de uso CadastrarRequisicao. As regras ficam no domínio. */
public record NovaRequisicao(
    Long usuarioId,
    String hospital,
    TipoComponente componente,
    TipoSanguineo tipoSanguineo,
    int quantidade
) {}
