package br.com.rotavital.alocacao.aplicacao.memoria;

import java.lang.reflect.Field;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import br.com.rotavital.alocacao.dominio.Requisicao;
import br.com.rotavital.alocacao.dominio.Requisicoes;

/** Repositório de requisições em memória, para testar casos de uso e cenários BDD sem banco. */
public class RequisicoesEmMemoria implements Requisicoes {

    private final Map<Long, Requisicao> dados = new LinkedHashMap<>();
    private long proximoId = 1;

    @Override
    public Requisicao salvar(Requisicao requisicao) {
        if (requisicao.getId() == null) {
            definirId(requisicao, proximoId++);
        }
        dados.put(requisicao.getId(), requisicao);
        return requisicao;
    }

    @Override
    public Optional<Requisicao> porId(Long id) {
        return Optional.ofNullable(dados.get(id));
    }

    @Override
    public Optional<Requisicao> porIdParaReserva(Long id) {
        return porId(id);
    }

    @Override
    public List<Requisicao> doSolicitante(Long usuarioId) {
        return dados.values().stream()
            .filter(requisicao -> usuarioId.equals(requisicao.getUsuarioId()))
            .sorted(Comparator.comparing(Requisicao::getId).reversed())
            .toList();
    }

    public int quantidade() {
        return dados.size();
    }

    /** Faz o papel do banco, que gera o ID ao gravar. */
    private static void definirId(Requisicao requisicao, long id) {
        try {
            Field campo = Requisicao.class.getDeclaredField("id");
            campo.setAccessible(true);
            campo.set(requisicao, id);
        } catch (ReflectiveOperationException erro) {
            throw new IllegalStateException(erro);
        }
    }
}
