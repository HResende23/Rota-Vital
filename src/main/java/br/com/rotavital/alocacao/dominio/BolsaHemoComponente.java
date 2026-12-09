package br.com.rotavital.alocacao.dominio;

import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;

/**
 * Bolsa de hemocomponente do estoque. Decide sozinha se está vencida, disponível e
 * elegível, sempre para uma data informada pelo relógio da aplicação.
 * <p>
 * As invariantes ficam no construtor. Não há Bean Validation aqui: "não cadastrar bolsa
 * vencida" é regra do cadastro (caso de uso CadastrarBolsa), não da bolsa. Uma bolsa que
 * vence no estoque continua existindo e precisa poder ser bloqueada.
 */
@Entity
public class BolsaHemoComponente {

    @Id
    private String codigo;

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private TipoComponente componente;

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private TipoSanguineo tipoSanguineo;

    @Column(nullable = false)
    private LocalDate validade;

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private StatusBolsa status;

    /** Só para o JPA. */
    protected BolsaHemoComponente() {
    }

    public BolsaHemoComponente(
            String codigo,
            TipoComponente componente,
            TipoSanguineo tipoSanguineo,
            LocalDate validade,
            StatusBolsa status) {
        if (codigo == null || codigo.isBlank()) {
            throw new DadoInvalidoException("O código da bolsa é obrigatório");
        }
        this.codigo = codigo;
        this.componente = exigir(componente, "O tipo de componente é obrigatório");
        this.tipoSanguineo = exigir(tipoSanguineo, "O tipo sanguíneo é obrigatório");
        this.validade = exigir(validade, "A validade é obrigatória");
        this.status = exigir(status, "O status da bolsa é obrigatório");
    }

    private static <T> T exigir(T valor, String mensagem) {
        if (valor == null) {
            throw new DadoInvalidoException(mensagem);
        }
        return valor;
    }

    /** Reserva a bolsa para uma requisição; só vale se ela estiver disponível na data. */
    public void reservar(LocalDate hoje) {
        if (!estaDisponivelEm(hoje)) {
            throw new RegraDeNegocioException("Bolsa indisponível para reserva");
        }
        this.status = StatusBolsa.RESERVADA;
    }

    /** Retira a bolsa de uso após um desvio térmico; somente uma avaliação técnica pode liberá-la. */
    public void bloquear() {
        this.status = StatusBolsa.INDISPONIVEL;
    }

    /** Uma bolsa que vence hoje ainda pode ser usada hoje. */
    public boolean estaVencidaEm(LocalDate data) {
        return validade.isBefore(data);
    }

    public boolean estaDisponivelEm(LocalDate data) {
        return status == StatusBolsa.DISPONIVEL && !estaVencidaEm(data);
    }

    /**
     * Elegível para uma requisição: mesmo componente, tipo compatível pela regra do
     * componente e disponível na data.
     */
    public boolean elegivelPara(TipoComponente componenteSolicitado, TipoSanguineo receptor,
                                LocalDate data) {
        return componente == componenteSolicitado
            && componenteSolicitado.compativel(tipoSanguineo, receptor)
            && estaDisponivelEm(data);
    }

    public String getCodigo() {
        return codigo;
    }

    public TipoComponente getComponente() {
        return componente;
    }

    public TipoSanguineo getTipoSanguineo() {
        return tipoSanguineo;
    }

    public LocalDate getValidade() {
        return validade;
    }

    public StatusBolsa getStatus() {
        return status;
    }
}
