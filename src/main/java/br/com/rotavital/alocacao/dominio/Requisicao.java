package br.com.rotavital.alocacao.dominio;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import jakarta.persistence.*;

/**
 * Raiz do agregado da Alocação. Nasce sempre válida e só aceita um lote de bolsas
 * que ela mesma confere: quantidade, bolsas distintas e elegibilidade na data.
 * Tudo ou nada.
 */
@Entity
// O PostgreSQL não indexa chaves estrangeiras sozinho; as telas listam requisições por usuário.
@Table(indexes = @Index(name = "idx_requisicao_usuario", columnList = "usuario_id"))
public class Requisicao {

    public static final int QUANTIDADE_MAXIMA = 1000;
    public static final int TAMANHO_MAXIMO_DO_HOSPITAL = 200;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String hospital;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TipoComponente componente;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TipoSanguineo tipoSanguineo;

    @Column(nullable = false)
    private int quantidade;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatusRequisicao status = StatusRequisicao.PENDENTE_ALOCACAO;

    @ManyToMany
    @JoinTable(name = "requisicao_bolsa",
        joinColumns = @JoinColumn(name = "requisicao_id"),
        inverseJoinColumns = @JoinColumn(name = "bolsa_codigo"),
        uniqueConstraints = @UniqueConstraint(columnNames = "bolsa_codigo"),
        indexes = @Index(name = "idx_requisicao_bolsa_requisicao", columnList = "requisicao_id"))
    private List<BolsaHemoComponente> bolsas = new ArrayList<>();

    // O solicitante é outro agregado: a requisição guarda só o identificador (DDD).
    // Nullable para preservar requisições anteriores ao cadastro de usuários.
    @Column(name = "usuario_id")
    private Long usuarioId;

    protected Requisicao() {}

    public Requisicao(Long usuarioId, String hospital, TipoComponente componente,
                      TipoSanguineo tipoSanguineo, int quantidade) {
        if (usuarioId == null) {
            throw new DadoInvalidoException("O solicitante é obrigatório");
        }
        if (hospital == null || hospital.isBlank()) {
            throw new DadoInvalidoException("O hospital é obrigatório");
        }
        if (hospital.length() > TAMANHO_MAXIMO_DO_HOSPITAL) {
            throw new DadoInvalidoException("O hospital deve ter no máximo "
                + TAMANHO_MAXIMO_DO_HOSPITAL + " caracteres");
        }
        if (componente == null) {
            throw new DadoInvalidoException("O componente é obrigatório");
        }
        if (tipoSanguineo == null) {
            throw new DadoInvalidoException("O tipo sanguíneo é obrigatório");
        }
        if (quantidade < 1 || quantidade > QUANTIDADE_MAXIMA) {
            throw new DadoInvalidoException("A quantidade deve estar entre 1 e " + QUANTIDADE_MAXIMA);
        }
        this.usuarioId = usuarioId;
        this.hospital = hospital;
        this.componente = componente;
        this.tipoSanguineo = tipoSanguineo;
        this.quantidade = quantidade;
    }

    /**
     * Reserva o lote e passa a requisição para ALOCADA. Confere tudo antes de mudar
     * qualquer estado: se uma bolsa falhar, nenhuma é reservada.
     */
    public void alocar(List<BolsaHemoComponente> selecionadas, LocalDate hoje) {
        if (!estaPendente()) {
            throw new RegraDeNegocioException("Requisição já alocada");
        }
        if (selecionadas.size() != quantidade
                || new HashSet<>(selecionadas.stream().map(BolsaHemoComponente::getCodigo).toList())
                    .size() != selecionadas.size()) {
            throw new DadoInvalidoException("Informe bolsas distintas na quantidade solicitada");
        }
        for (BolsaHemoComponente bolsa : selecionadas) {
            if (!bolsa.elegivelPara(componente, tipoSanguineo, hoje)) {
                throw new RegraDeNegocioException("A bolsa " + bolsa.getCodigo()
                    + " não está mais elegível; consulte nova proposta");
            }
        }
        selecionadas.forEach(bolsa -> bolsa.reservar(hoje));
        this.bolsas.addAll(selecionadas);
        this.status = StatusRequisicao.ALOCADA;
    }

    public boolean estaPendente() {
        return status == StatusRequisicao.PENDENTE_ALOCACAO;
    }

    public Long getId() { return id; }
    public Long getUsuarioId() { return usuarioId; }
    public String getHospital() { return hospital; }
    public TipoComponente getComponente() { return componente; }
    public TipoSanguineo getTipoSanguineo() { return tipoSanguineo; }
    public int getQuantidade() { return quantidade; }
    public StatusRequisicao getStatus() { return status; }
    public List<BolsaHemoComponente> getBolsas() { return List.copyOf(bolsas); }
}
