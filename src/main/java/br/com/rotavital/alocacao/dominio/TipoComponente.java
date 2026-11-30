package br.com.rotavital.alocacao.dominio;

/**
 * Hemocomponentes atendidos pelo protótipo. Cada um conhece a faixa térmica usada no
 * monitoramento da remessa e a regra de compatibilidade usada na alocação
 * (valores e regras didáticos).
 */
public enum TipoComponente {
    CONCENTRADO_HEMACIAS("Concentrado de hemácias", new FaixaTermica(2.0, 6.0),
        new CompatibilidadeHemacias()),
    PLASMA("Plasma", new FaixaTermica(-30.0, -18.0), new CompatibilidadeTipoIdentico()),
    PLAQUETAS("Plaquetas", new FaixaTermica(20.0, 24.0), new CompatibilidadeTipoIdentico());

    private final String rotulo;
    private final FaixaTermica faixaTermica;
    private final RegraDeCompatibilidade regraDeCompatibilidade;

    TipoComponente(String rotulo, FaixaTermica faixaTermica,
                   RegraDeCompatibilidade regraDeCompatibilidade) {
        this.rotulo = rotulo;
        this.faixaTermica = faixaTermica;
        this.regraDeCompatibilidade = regraDeCompatibilidade;
    }

    /** Diz se a bolsa de um doador deste componente pode ser usada no receptor. */
    public boolean compativel(TipoSanguineo doador, TipoSanguineo receptor) {
        return regraDeCompatibilidade.compativel(doador, receptor);
    }

    public String getRotulo() { return rotulo; }
    public FaixaTermica getFaixaTermica() { return faixaTermica; }
    public RegraDeCompatibilidade getRegraDeCompatibilidade() { return regraDeCompatibilidade; }
}
