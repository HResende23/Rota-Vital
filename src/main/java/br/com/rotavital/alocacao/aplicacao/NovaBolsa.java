package br.com.rotavital.alocacao.aplicacao;

import java.time.LocalDate;
import br.com.rotavital.alocacao.dominio.StatusBolsa;
import br.com.rotavital.alocacao.dominio.TipoComponente;
import br.com.rotavital.alocacao.dominio.TipoSanguineo;

/** Entrada do caso de uso CadastrarBolsa. */
public record NovaBolsa(
    String codigo,
    TipoComponente componente,
    TipoSanguineo tipoSanguineo,
    LocalDate validade,
    StatusBolsa status
) {}
