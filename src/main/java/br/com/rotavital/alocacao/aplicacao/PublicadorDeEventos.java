package br.com.rotavital.alocacao.aplicacao;

/** Porta para publicar eventos de domínio, como a {@code ReservaConfirmada}. */
public interface PublicadorDeEventos {

    void publicar(Object evento);
}
