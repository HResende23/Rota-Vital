package br.com.rotavital.alocacao.dominio;

import java.util.Arrays;

/** Objeto de valor: o tipo sanguíneo é a combinação de um grupo ABO com um fator Rh. */
public enum TipoSanguineo {
    A_POSITIVO(GrupoAbo.A, FatorRh.POSITIVO, "A+"),
    A_NEGATIVO(GrupoAbo.A, FatorRh.NEGATIVO, "A−"),
    B_POSITIVO(GrupoAbo.B, FatorRh.POSITIVO, "B+"),
    B_NEGATIVO(GrupoAbo.B, FatorRh.NEGATIVO, "B−"),
    AB_POSITIVO(GrupoAbo.AB, FatorRh.POSITIVO, "AB+"),
    AB_NEGATIVO(GrupoAbo.AB, FatorRh.NEGATIVO, "AB−"),
    O_POSITIVO(GrupoAbo.O, FatorRh.POSITIVO, "O+"),
    O_NEGATIVO(GrupoAbo.O, FatorRh.NEGATIVO, "O−");

    private final GrupoAbo grupo;
    private final FatorRh fator;
    private final String rotulo;

    TipoSanguineo(GrupoAbo grupo, FatorRh fator, String rotulo) {
        this.grupo = grupo;
        this.fator = fator;
        this.rotulo = rotulo;
    }

    public static TipoSanguineo de(GrupoAbo grupo, FatorRh fator) {
        return Arrays.stream(values())
            .filter(tipo -> tipo.grupo == grupo && tipo.fator == fator)
            .findFirst()
            .orElseThrow();
    }

    public GrupoAbo getGrupo() { return grupo; }
    public FatorRh getFator() { return fator; }
    public String getRotulo() { return rotulo; }
}
