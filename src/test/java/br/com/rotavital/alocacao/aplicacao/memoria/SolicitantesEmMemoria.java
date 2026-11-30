package br.com.rotavital.alocacao.aplicacao.memoria;

import java.util.HashSet;
import java.util.Set;
import br.com.rotavital.alocacao.aplicacao.Solicitantes;

public class SolicitantesEmMemoria implements Solicitantes {

    private final Set<Long> ids = new HashSet<>();

    public void cadastrar(Long id) {
        ids.add(id);
    }

    @Override
    public boolean existe(Long id) {
        return ids.contains(id);
    }
}
