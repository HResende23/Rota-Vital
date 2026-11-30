package br.com.rotavital.service;

import org.springframework.stereotype.Service;
import br.com.rotavital.alocacao.dominio.TipoComponente;
import br.com.rotavital.alocacao.dominio.TipoSanguineo;

/** Regras exclusivamente didáticas do protótipo, sem validação clínica. */
@Service
public class CompatibilidadeService {
    public boolean compativel(TipoComponente componente, TipoSanguineo doador,
                              TipoSanguineo receptor) {
        // A regra agora mora no domínio: cada componente escolhe a sua estratégia.
        return componente.compativel(doador, receptor);
    }
}
