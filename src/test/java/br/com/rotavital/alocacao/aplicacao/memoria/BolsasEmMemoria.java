package br.com.rotavital.alocacao.aplicacao.memoria;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import br.com.rotavital.alocacao.dominio.BolsaHemoComponente;
import br.com.rotavital.alocacao.dominio.Bolsas;
import br.com.rotavital.alocacao.dominio.TipoComponente;

/** Estoque em memória, para testar casos de uso e cenários BDD sem banco. */
public class BolsasEmMemoria implements Bolsas {

    private final Map<String, BolsaHemoComponente> dados = new LinkedHashMap<>();
    private RuntimeException falhaAoSalvar;

    @Override
    public List<BolsaHemoComponente> todas() {
        return List.copyOf(dados.values());
    }

    @Override
    public boolean existe(String codigo) {
        return dados.containsKey(codigo);
    }

    @Override
    public BolsaHemoComponente salvar(BolsaHemoComponente bolsa) {
        if (falhaAoSalvar != null) {
            throw falhaAoSalvar;
        }
        dados.put(bolsa.getCodigo(), bolsa);
        return bolsa;
    }

    /** O banco real já filtra por componente, situação e validade; a ordem fica com o domínio. */
    @Override
    public List<BolsaHemoComponente> candidatasPara(TipoComponente componente, LocalDate hoje) {
        return dados.values().stream()
            .filter(bolsa -> bolsa.getComponente() == componente && bolsa.estaDisponivelEm(hoje))
            .toList();
    }

    @Override
    public List<BolsaHemoComponente> paraReserva(List<String> codigos) {
        return codigos.stream().sorted().map(dados::get).filter(Objects::nonNull).toList();
    }

    public BolsaHemoComponente porCodigo(String codigo) {
        return dados.get(codigo);
    }

    public void falharAoSalvar(RuntimeException erro) {
        this.falhaAoSalvar = erro;
    }
}
