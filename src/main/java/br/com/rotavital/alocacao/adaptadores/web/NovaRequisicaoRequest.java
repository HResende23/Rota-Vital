package br.com.rotavital.alocacao.adaptadores.web;

import jakarta.validation.constraints.*;
import br.com.rotavital.alocacao.aplicacao.NovaRequisicao;
import br.com.rotavital.alocacao.dominio.TipoComponente;
import br.com.rotavital.alocacao.dominio.TipoSanguineo;

/** Corpo JSON de POST /api/v1/requisicoes. Valida o formato; as regras são do domínio. */
public record NovaRequisicaoRequest(
    @NotNull @Positive Long usuarioId,
    @NotBlank @Size(max = 200) String hospital,
    @NotNull TipoComponente componente,
    @NotNull TipoSanguineo tipoSanguineo,
    @Min(1) @Max(1000) int quantidade
) {
    public NovaRequisicao paraComando() {
        return new NovaRequisicao(usuarioId, hospital, componente, tipoSanguineo, quantidade);
    }
}
