package br.com.rotavital.alocacao.bdd;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import br.com.rotavital.alocacao.aplicacao.BolsaResposta;
import br.com.rotavital.alocacao.aplicacao.ConfirmacaoReserva;
import br.com.rotavital.alocacao.aplicacao.NovaRequisicao;
import br.com.rotavital.alocacao.aplicacao.PropostaAlocacao;
import br.com.rotavital.alocacao.aplicacao.RequisicaoResposta;
import br.com.rotavital.alocacao.aplicacao.memoria.CenarioDeAlocacao;
import br.com.rotavital.alocacao.dominio.BolsaHemoComponente;
import br.com.rotavital.alocacao.dominio.DadoInvalidoException;
import br.com.rotavital.alocacao.dominio.RecursoNaoEncontradoException;
import br.com.rotavital.alocacao.dominio.RegraDeNegocioException;
import br.com.rotavital.alocacao.dominio.ReservaConfirmada;
import br.com.rotavital.alocacao.dominio.StatusBolsa;
import br.com.rotavital.alocacao.dominio.StatusRequisicao;
import br.com.rotavital.alocacao.dominio.TipoComponente;
import br.com.rotavital.alocacao.dominio.TipoSanguineo;
import io.cucumber.datatable.DataTable;
import io.cucumber.java.ParameterType;
import io.cucumber.java.pt.Dado;
import io.cucumber.java.pt.Entao;
import io.cucumber.java.pt.Quando;

/**
 * Passos dos cenários de features/alocacao. Cada cenário simula uma requisição:
 * "Dado" monta o relógio e o estoque, "Quando" chama um caso de uso como a API ou a
 * tela chamariam, e "Então" confere a resposta e a situação das bolsas.
 * Roda sobre o {@link CenarioDeAlocacao}: sem Spring e sem banco.
 */
public class PassosDaAlocacao {

    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    /** Tipo de recusa, na linguagem do cenário. Na API: 400, 409 e 404. */
    enum Recusa {
        DADO_INVALIDO(DadoInvalidoException.class),
        REGRA_DE_NEGOCIO(RegraDeNegocioException.class),
        RECURSO_INEXISTENTE(RecursoNaoEncontradoException.class);

        private final Class<? extends RuntimeException> excecao;

        Recusa(Class<? extends RuntimeException> excecao) {
            this.excecao = excecao;
        }
    }

    private CenarioDeAlocacao mundo;
    private final Map<String, Long> idsDosSolicitantes = new HashMap<>();
    private Long requisicaoId;
    private PropostaAlocacao proposta;
    private RuntimeException recusa;
    private int eventosAntesDaAcao;

    // ---- Tipos de parâmetro: como o texto do cenário vira objeto do domínio ----

    @ParameterType("\\d{2}/\\d{2}/\\d{4}")
    public LocalDate data(String texto) {
        return LocalDate.parse(texto, DATA);
    }

    @ParameterType("CONCENTRADO_HEMACIAS|PLASMA|PLAQUETAS")
    public TipoComponente componente(String nome) {
        return TipoComponente.valueOf(nome);
    }

    /** Aceita o rótulo da tela ("O−", com o sinal de menos) e também "O-", com hífen. */
    @ParameterType("(?:AB|A|B|O)[+−-]")
    public TipoSanguineo tipo(String rotulo) {
        String normalizado = rotulo.replace('-', '−');
        return Arrays.stream(TipoSanguineo.values())
            .filter(tipo -> tipo.getRotulo().equals(normalizado))
            .findFirst()
            .orElseThrow(() -> new IllegalArgumentException("Tipo sanguíneo desconhecido: " + rotulo));
    }

    @ParameterType("Hospital \\p{Lu}\\p{L}*")
    public String hospital(String nome) {
        return nome;
    }

    /** Lista de códigos entre aspas, separados por vírgula: "B101, B102". */
    @ParameterType("\"([^\"]*)\"")
    public List<String> codigos(String lista) {
        return Arrays.stream(lista.split(",")).map(String::strip).filter(codigo -> !codigo.isEmpty()).toList();
    }

    @ParameterType("PENDENTE_ALOCACAO|ALOCADA")
    public StatusRequisicao situacaoDaRequisicao(String nome) {
        return StatusRequisicao.valueOf(nome);
    }

    @ParameterType("DISPONIVEL|RESERVADA|INDISPONIVEL")
    public StatusBolsa situacaoDaBolsa(String nome) {
        return StatusBolsa.valueOf(nome);
    }

    @ParameterType("dado inválido|regra de negócio|recurso inexistente")
    public Recusa recusa(String texto) {
        return switch (texto) {
            case "dado inválido" -> Recusa.DADO_INVALIDO;
            case "regra de negócio" -> Recusa.REGRA_DE_NEGOCIO;
            default -> Recusa.RECURSO_INEXISTENTE;
        };
    }

    @ParameterType("aparece|não aparece")
    public Boolean aparece(String texto) {
        return texto.equals("aparece");
    }

    // ---- Dado: o mundo antes da ação ----

    @Dado("(que )hoje é {data}")
    public void hojeE(LocalDate hoje) {
        mundo = new CenarioDeAlocacao(hoje);
    }

    /** As bolsas entram como já estariam no banco, inclusive vencidas ou reservadas. */
    @Dado("(que )o estoque tem as bolsas:")
    public void oEstoqueTemAsBolsas(DataTable tabela) {
        for (Map<String, String> linha : tabela.asMaps()) {
            mundo().bolsas.salvar(new BolsaHemoComponente(linha.get("código"),
                componente(linha.get("componente")), tipo(linha.get("tipo")),
                data(linha.get("validade")), situacaoDaBolsa(linha.get("situação"))));
        }
    }

    @Dado("(que )o estoque tem a bolsa {string} de {componente} {tipo} válida até {data}")
    public void oEstoqueTemABolsa(String codigo, TipoComponente componente, TipoSanguineo tipo,
                                  LocalDate validade) {
        mundo().bolsas.salvar(new BolsaHemoComponente(codigo, componente, tipo, validade, StatusBolsa.DISPONIVEL));
    }

    @Dado("(que )o {hospital} está cadastrado como solicitante")
    public void cadastrarSolicitante(String hospital) {
        mundo().solicitantes.cadastrar(idDoSolicitante(hospital));
    }

    /** Cria a requisição pelo próprio caso de uso; se ela for recusada, o cenário para aqui. */
    @Dado("(que )o {hospital} pediu {int} bolsa(s) de {componente} para um paciente {tipo}")
    public void requisicaoPendente(String hospital, int quantidade, TipoComponente componente,
                                   TipoSanguineo tipo) {
        cadastrarSolicitante(hospital);
        requisicaoId = mundo().cadastrarRequisicao().executar(
            new NovaRequisicao(idDoSolicitante(hospital), hospital, componente, tipo, quantidade)).id();
    }

    @Dado("(que )a reserva da(s) bolsa(s) {codigos} já foi confirmada")
    public void reservaJaConfirmada(List<String> codigos) {
        mundo().confirmarReserva().executar(requisicaoId, new ConfirmacaoReserva(codigos));
    }

    // ---- Quando: a requisição que chega ----

    @Quando("o {hospital} pede {int} bolsa(s) de {componente} para um paciente {tipo}")
    public void pede(String hospital, int quantidade, TipoComponente componente, TipoSanguineo tipo) {
        tentar(() -> requisicaoId = mundo().cadastrarRequisicao().executar(
            new NovaRequisicao(idDoSolicitante(hospital), hospital, componente, tipo, quantidade)).id());
    }

    @Quando("chega uma requisição do {hospital} com o nome do hospital em branco")
    public void requisicaoSemHospital(String hospital) {
        tentar(() -> requisicaoId = mundo().cadastrarRequisicao().executar(new NovaRequisicao(
            idDoSolicitante(hospital), "  ", TipoComponente.PLASMA, TipoSanguineo.O_NEGATIVO, 1)).id());
    }

    @Quando("o operador pede a proposta de alocação")
    public void pedeAProposta() {
        tentar(() -> proposta = mundo().proporAlocacao().executar(requisicaoId));
    }

    @Quando("o operador confirma a reserva da(s) bolsa(s) {codigos}")
    public void confirmaAReserva(List<String> codigos) {
        tentar(() -> mundo().confirmarReserva().executar(requisicaoId, new ConfirmacaoReserva(codigos)));
    }

    // ---- Então: a resposta e o estado depois da ação ----

    @Entao("a requisição fica/continua {situacaoDaRequisicao}")
    public void situacaoDaRequisicao(StatusRequisicao esperada) {
        assertEquals(esperada, requisicao().status(), () -> "situação da requisição" + motivoDaRecusa());
    }

    @Entao("a requisição ainda não tem bolsas")
    public void requisicaoSemBolsas() {
        assertTrue(requisicao().codigosBolsas().isEmpty(), "a requisição não deveria ter bolsas");
    }

    @Entao("a(s) bolsa(s) {codigos} fica/ficam/continua/continuam {situacaoDaBolsa}")
    public void situacaoDasBolsas(List<String> codigos, StatusBolsa esperada) {
        for (String codigo : codigos) {
            BolsaHemoComponente bolsa = mundo().bolsas.porCodigo(codigo);
            assertNotNull(bolsa, "a bolsa " + codigo + " não está no estoque do cenário");
            assertEquals(esperada, bolsa.getStatus(), () -> "situação da bolsa " + codigo + motivoDaRecusa());
        }
    }

    /** A ordem importa: é a ordem FEFO em que a proposta sugere as bolsas. */
    @Entao("a proposta traz a(s) bolsa(s) {codigos}")
    public void propostaTraz(List<String> codigos) {
        assertEquals(codigos, codigosDaProposta(), "bolsas da proposta, na ordem");
    }

    @Entao("a proposta informa {int} faltante(s)")
    public void faltantes(int faltantes) {
        assertEquals(faltantes, proposta().faltantes(), "bolsas faltantes");
    }

    @Entao("a bolsa {string} {aparece} na proposta")
    public void bolsaNaProposta(String codigo, Boolean deveAparecer) {
        assertEquals(deveAparecer, codigosDaProposta().contains(codigo),
            () -> "a bolsa " + codigo + (deveAparecer ? " deveria" : " não deveria") + " estar na proposta");
    }

    @Entao("o pedido é recusado por {recusa}: {string}")
    public void recusado(Recusa tipo, String mensagem) {
        assertNotNull(recusa, "o pedido deveria ter sido recusado");
        assertInstanceOf(tipo.excecao, recusa, "tipo da recusa");
        assertEquals(mensagem, recusa.getMessage());
    }

    @Entao("nenhuma requisição é registrada")
    public void nenhumaRequisicao() {
        assertEquals(0, mundo().requisicoes.quantidade(), "requisições registradas");
    }

    @Entao("o monitoramento é avisado da reserva")
    public void monitoramentoAvisado() {
        assertEquals(List.of(new ReservaConfirmada(requisicaoId)), eventosDaAcao(),
            () -> "eventos publicados" + motivoDaRecusa());
    }

    @Entao("o monitoramento não é avisado")
    public void monitoramentoNaoAvisado() {
        assertEquals(List.of(), eventosDaAcao(), "nenhum evento deveria ter sido publicado");
    }

    // ---- Apoio ----

    private CenarioDeAlocacao mundo() {
        if (mundo == null) {
            throw new IllegalStateException("Comece o cenário com \"Dado que hoje é dd/mm/aaaa\"");
        }
        return mundo;
    }

    /** Cada hospital do cenário tem um solicitante com ID fixo; só existe se for cadastrado. */
    private Long idDoSolicitante(String hospital) {
        return idsDosSolicitantes.computeIfAbsent(hospital, nome -> (long) idsDosSolicitantes.size() + 1);
    }

    /** Executa a ação do "Quando" e guarda a recusa do domínio, como a API guardaria a resposta. */
    private void tentar(Runnable acao) {
        eventosAntesDaAcao = mundo().eventos.publicados().size();
        recusa = null;
        try {
            acao.run();
        } catch (DadoInvalidoException | RegraDeNegocioException | RecursoNaoEncontradoException erro) {
            recusa = erro;
        }
    }

    private RequisicaoResposta requisicao() {
        assertNotNull(requisicaoId, () -> "nenhuma requisição foi criada" + motivoDaRecusa());
        return mundo().consultarRequisicoes().porId(requisicaoId);
    }

    private PropostaAlocacao proposta() {
        assertNull(recusa, () -> "a proposta foi recusada" + motivoDaRecusa());
        assertNotNull(proposta, "o operador não pediu a proposta");
        return proposta;
    }

    private List<String> codigosDaProposta() {
        return proposta().bolsas().stream().map(BolsaResposta::codigo).toList();
    }

    private List<Object> eventosDaAcao() {
        List<Object> publicados = mundo().eventos.publicados();
        return publicados.subList(eventosAntesDaAcao, publicados.size());
    }

    private String motivoDaRecusa() {
        return recusa == null ? "" : "; o pedido foi recusado: " + recusa.getMessage();
    }
}
