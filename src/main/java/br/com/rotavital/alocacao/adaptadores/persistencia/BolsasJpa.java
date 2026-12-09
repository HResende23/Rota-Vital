package br.com.rotavital.alocacao.adaptadores.persistencia;

import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Component;
import br.com.rotavital.alocacao.dominio.BolsaHemoComponente;
import br.com.rotavital.alocacao.dominio.Bolsas;
import br.com.rotavital.alocacao.dominio.StatusBolsa;
import br.com.rotavital.alocacao.dominio.TipoComponente;

/** Adaptador: implementa a porta Bolsas com o Spring Data JPA. */
@Component
public class BolsasJpa implements Bolsas {

    private final BolsaHemoComponenteRepository repositorio;

    public BolsasJpa(BolsaHemoComponenteRepository repositorio) {
        this.repositorio = repositorio;
    }

    @Override
    public List<BolsaHemoComponente> todas() {
        return repositorio.findAll();
    }

    @Override
    public boolean existe(String codigo) {
        return repositorio.existsById(codigo);
    }

    @Override
    public BolsaHemoComponente salvar(BolsaHemoComponente bolsa) {
        return repositorio.save(bolsa);
    }

    /** O banco já filtra o grosso (componente, situação e validade); a escolha é da SelecaoFefo. */
    @Override
    public List<BolsaHemoComponente> candidatasPara(TipoComponente componente, LocalDate hoje) {
        return repositorio.findByComponenteAndStatusAndValidadeGreaterThanEqualOrderByValidadeAscCodigoAsc(
            componente, StatusBolsa.DISPONIVEL, hoje);
    }

    @Override
    public List<BolsaHemoComponente> paraReserva(List<String> codigos) {
        return repositorio.buscarParaReserva(codigos);
    }
}
