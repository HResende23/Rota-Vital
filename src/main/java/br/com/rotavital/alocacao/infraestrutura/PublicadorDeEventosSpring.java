package br.com.rotavital.alocacao.infraestrutura;

import org.springframework.context.ApplicationEventPublisher;
import br.com.rotavital.alocacao.aplicacao.PublicadorDeEventos;

/**
 * Implementa a porta de eventos com o Spring. Os ouvintes rodam de forma síncrona,
 * na mesma transação de quem publicou.
 */
public class PublicadorDeEventosSpring implements PublicadorDeEventos {

    private final ApplicationEventPublisher publicador;

    public PublicadorDeEventosSpring(ApplicationEventPublisher publicador) {
        this.publicador = publicador;
    }

    @Override
    public void publicar(Object evento) {
        publicador.publishEvent(evento);
    }
}
