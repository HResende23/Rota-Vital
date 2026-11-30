package br.com.rotavital.alocacao.dominio;

import java.util.List;
import java.util.Optional;

/** Porta de repositório do agregado Requisicao. Quem implementa é um adaptador de persistência. */
public interface Requisicoes {

    Requisicao salvar(Requisicao requisicao);

    Optional<Requisicao> porId(Long id);

    /** Busca com bloqueio pessimista, para a reserva: requisição primeiro, bolsas depois. */
    Optional<Requisicao> porIdParaReserva(Long id);

    /** Requisições do solicitante, da mais recente para a mais antiga. */
    List<Requisicao> doSolicitante(Long usuarioId);
}
