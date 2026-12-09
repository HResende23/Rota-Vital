package br.com.rotavital.alocacao.dominio;

import java.time.LocalDate;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;

/**
 * Serviço de domínio da proposta: entre as candidatas, escolhe as bolsas elegíveis
 * que vencem primeiro (FEFO, first expired, first out), com desempate pelo código,
 * até a quantidade pedida.
 */
public final class SelecaoFefo {

    private static final Comparator<BolsaHemoComponente> VENCE_PRIMEIRO =
        Comparator.comparing(BolsaHemoComponente::getValidade)
            .thenComparing(BolsaHemoComponente::getCodigo);

    public List<BolsaHemoComponente> selecionar(Requisicao requisicao,
                                                Collection<BolsaHemoComponente> candidatas,
                                                LocalDate hoje) {
        return candidatas.stream()
            .filter(bolsa -> bolsa.elegivelPara(requisicao.getComponente(),
                requisicao.getTipoSanguineo(), hoje))
            .sorted(VENCE_PRIMEIRO)
            .limit(requisicao.getQuantidade())
            .toList();
    }
}
