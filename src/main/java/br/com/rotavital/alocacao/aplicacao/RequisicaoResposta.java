package br.com.rotavital.alocacao.aplicacao;

import java.util.List;
import br.com.rotavital.alocacao.dominio.BolsaHemoComponente;
import br.com.rotavital.alocacao.dominio.Requisicao;
import br.com.rotavital.alocacao.dominio.StatusRequisicao;
import br.com.rotavital.alocacao.dominio.TipoComponente;
import br.com.rotavital.alocacao.dominio.TipoSanguineo;

/** Saída dos casos de uso de requisição, montada ainda dentro da transação. */
public record RequisicaoResposta(
    Long id, Long usuarioId, String hospital, TipoComponente componente, TipoSanguineo tipoSanguineo,
    int quantidade, StatusRequisicao status, List<String> codigosBolsas
) {
    public static RequisicaoResposta de(Requisicao requisicao) {
        return new RequisicaoResposta(requisicao.getId(), requisicao.getUsuarioId(),
            requisicao.getHospital(), requisicao.getComponente(), requisicao.getTipoSanguineo(),
            requisicao.getQuantidade(), requisicao.getStatus(),
            requisicao.getBolsas().stream().map(BolsaHemoComponente::getCodigo).toList());
    }
}
