package br.com.rotavital.alocacao.dominio;

import br.com.rotavital.model.User;


import java.util.ArrayList;
import java.util.List;
import jakarta.persistence.*;

@Entity
// O PostgreSQL não indexa chaves estrangeiras sozinho; as telas listam requisições por usuário.
@Table(indexes = @Index(name = "idx_requisicao_usuario", columnList = "usuario_id"))
public class Requisicao {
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

    // Nullable para preservar requisições anteriores ao cadastro de usuários.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_id")
    private User usuario;

    protected Requisicao() {}

    public Requisicao(User usuario, String hospital, TipoComponente componente,
                      TipoSanguineo tipoSanguineo, int quantidade) {
        this(hospital, componente, tipoSanguineo, quantidade);
        this.usuario = java.util.Objects.requireNonNull(usuario, "Usuário obrigatório");
    }

    public User getUsuario() { return usuario; }

    private Requisicao(String hospital, TipoComponente componente,
                      TipoSanguineo tipoSanguineo, int quantidade) {
        this.hospital = hospital;
        this.componente = componente;
        this.tipoSanguineo = tipoSanguineo;
        this.quantidade = quantidade;
    }

    public void alocar(List<BolsaHemoComponente> bolsas) {
        if (status != StatusRequisicao.PENDENTE_ALOCACAO || bolsas.size() != quantidade) {
            throw new IllegalStateException("Requisição não pode ser alocada");
        }
        this.bolsas.addAll(bolsas);
        this.status = StatusRequisicao.ALOCADA;
    }

    public Long getId() { return id; }
    public String getHospital() { return hospital; }
    public TipoComponente getComponente() { return componente; }
    public TipoSanguineo getTipoSanguineo() { return tipoSanguineo; }
    public int getQuantidade() { return quantidade; }
    public StatusRequisicao getStatus() { return status; }
    public List<BolsaHemoComponente> getBolsas() { return List.copyOf(bolsas); }
}
