package br.com.rotavital.alocacao.dominio;

/** Grupo do sistema ABO. */
public enum GrupoAbo {
    O, A, B, AB;

    /**
     * Regra didática para hemácias: O doa para todos, AB recebe de todos e o mesmo
     * grupo é compatível.
     */
    public boolean podeDoarHemaciasPara(GrupoAbo receptor) {
        return this == O || this == receptor || receptor == AB;
    }
}
