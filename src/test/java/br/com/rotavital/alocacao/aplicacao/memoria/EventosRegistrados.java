package br.com.rotavital.alocacao.aplicacao.memoria;

import java.util.ArrayList;
import java.util.List;
import br.com.rotavital.alocacao.aplicacao.PublicadorDeEventos;

/** Guarda os eventos publicados para o teste conferir. */
public class EventosRegistrados implements PublicadorDeEventos {

    private final List<Object> publicados = new ArrayList<>();

    @Override
    public void publicar(Object evento) {
        publicados.add(evento);
    }

    public List<Object> publicados() {
        return List.copyOf(publicados);
    }
}
