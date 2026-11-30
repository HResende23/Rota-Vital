package br.com.rotavital.alocacao.dominio;

/** Concentrado de hemácias: precisa ser compatível no grupo ABO e no fator Rh. */
public final class CompatibilidadeHemacias implements RegraDeCompatibilidade {

    @Override
    public boolean compativel(TipoSanguineo doador, TipoSanguineo receptor) {
        return doador.getGrupo().podeDoarHemaciasPara(receptor.getGrupo())
            && doador.getFator().podeDoarPara(receptor.getFator());
    }
}
