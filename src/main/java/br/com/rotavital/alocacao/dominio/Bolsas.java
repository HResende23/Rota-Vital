package br.com.rotavital.alocacao.dominio;

import java.time.LocalDate;
import java.util.List;

/** Porta de repositório do estoque de bolsas. Quem implementa é um adaptador de persistência. */
public interface Bolsas {

    List<BolsaHemoComponente> todas();

    boolean existe(String codigo);

    BolsaHemoComponente salvar(BolsaHemoComponente bolsa);

    /**
     * Candidatas a uma proposta: do componente, disponíveis e dentro da validade na
     * data. A escolha final é da {@link SelecaoFefo}.
     */
    List<BolsaHemoComponente> candidatasPara(TipoComponente componente, LocalDate hoje);

    /** Busca com bloqueio pessimista, sempre na ordem do código, para a reserva. */
    List<BolsaHemoComponente> paraReserva(List<String> codigos);
}
