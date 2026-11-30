package br.com.rotavital.alocacao.dominio;

import java.time.LocalDate;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * Bolsa de hemocomponente do estoque. Decide sozinha se está vencida, disponível e
 * elegível, sempre para uma data informada pelo relógio da aplicação.
 */
@Entity
public class BolsaHemoComponente {

    @Id
    @NotBlank(message = "O código da bolsa é obrigatório")
    private String codigo;

    @NotNull(message = "O tipo de componente é obrigatório")
    @Enumerated(EnumType.STRING)
    private TipoComponente componente;

    @NotNull(message = "O tipo sanguíneo é obrigatório")
    @Enumerated(EnumType.STRING)
    private TipoSanguineo tipoSanguineo;

    @NotNull(message = "A validade é obrigatória")
    @FutureOrPresent(message = "A validade não pode estar no passado")
    private LocalDate validade;

    @NotNull(message = "O status da bolsa é obrigatório")
    @Enumerated(EnumType.STRING)
    private StatusBolsa status;

    public BolsaHemoComponente() {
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
