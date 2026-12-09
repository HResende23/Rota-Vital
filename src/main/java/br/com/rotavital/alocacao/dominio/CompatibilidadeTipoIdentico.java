package br.com.rotavital.alocacao.dominio;

/** Plasma e plaquetas: no escopo acadêmico do protótipo, só o tipo idêntico é aceito. */
public final class CompatibilidadeTipoIdentico implements RegraDeCompatibilidade {

    @Override
    public boolean compativel(TipoSanguineo doador, TipoSanguineo receptor) {
        return doador == receptor;
    }
}
