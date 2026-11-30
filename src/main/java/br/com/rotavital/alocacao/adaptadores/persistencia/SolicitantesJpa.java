package br.com.rotavital.alocacao.adaptadores.persistencia;

import org.springframework.stereotype.Component;
import br.com.rotavital.alocacao.aplicacao.Solicitantes;
import br.com.rotavital.repository.UserRepository;

/** Adaptador: o solicitante é um usuário do cadastro de acesso. */
@Component
public class SolicitantesJpa implements Solicitantes {

    private final UserRepository usuarios;

    public SolicitantesJpa(UserRepository usuarios) {
        this.usuarios = usuarios;
    }

    @Override
    public boolean existe(Long id) {
        return usuarios.existsById(id);
    }
}
