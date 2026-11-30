package br.com.rotavital.alocacao.dominio;

/**
 * Estratégia de compatibilidade entre doador e receptor. Cada componente escolhe a
 * sua; um componente novo traz a própria regra sem alterar as existentes.
 * Regras exclusivamente didáticas, sem validação clínica.
 */
public interface RegraDeCompatibilidade {

    boolean compativel(TipoSanguineo doador, TipoSanguineo receptor);
}
