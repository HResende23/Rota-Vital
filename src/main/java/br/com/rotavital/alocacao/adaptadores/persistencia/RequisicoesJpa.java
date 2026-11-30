package br.com.rotavital.alocacao.adaptadores.persistencia;

import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;
import br.com.rotavital.alocacao.dominio.Requisicao;
import br.com.rotavital.alocacao.dominio.Requisicoes;

/** Adaptador: implementa a porta Requisicoes com o Spring Data JPA. */
@Component
public class RequisicoesJpa implements Requisicoes {

    private final RequisicaoRepository repositorio;

    public RequisicoesJpa(RequisicaoRepository repositorio) {
        this.repositorio = repositorio;
    }

    @Override
    public Requisicao salvar(Requisicao requisicao) {
        return repositorio.save(requisicao);
    }

    @Override
    public Optional<Requisicao> porId(Long id) {
        return repositorio.findById(id);
    }

    @Override
    public Optional<Requisicao> porIdParaReserva(Long id) {
        return repositorio.buscarParaReserva(id);
    }

    @Override
    public List<Requisicao> doSolicitante(Long usuarioId) {
        return repositorio.findByUsuarioIdOrderByIdDesc(usuarioId);
    }
}
