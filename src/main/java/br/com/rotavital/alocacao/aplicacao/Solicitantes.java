package br.com.rotavital.alocacao.aplicacao;

/** Porta para saber se o solicitante existe, sem a Alocação depender do cadastro de usuários. */
public interface Solicitantes {

    boolean existe(Long id);
}
