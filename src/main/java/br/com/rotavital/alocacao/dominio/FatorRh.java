package br.com.rotavital.alocacao.dominio;

/** Fator Rh do tipo sanguíneo. */
public enum FatorRh {
    POSITIVO, NEGATIVO;

    /** Rh negativo doa para positivo e negativo; Rh positivo só doa para positivo. */
    public boolean podeDoarPara(FatorRh receptor) {
        return this == NEGATIVO || receptor == POSITIVO;
    }
}
