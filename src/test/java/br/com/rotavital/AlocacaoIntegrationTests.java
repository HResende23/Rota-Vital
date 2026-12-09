package br.com.rotavital;

import br.com.rotavital.alocacao.adaptadores.persistencia.*;
import br.com.rotavital.alocacao.aplicacao.*;
import br.com.rotavital.alocacao.dominio.*;

import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import br.com.rotavital.model.*;
import br.com.rotavital.repository.*;
import static br.com.rotavital.alocacao.dominio.TipoComponente.*;
import static br.com.rotavital.alocacao.dominio.TipoSanguineo.*;
import static br.com.rotavital.alocacao.dominio.StatusBolsa.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@org.springframework.security.test.context.support.WithMockUser(username = "solicitante@example.com")
@AutoConfigureMockMvc
class AlocacaoIntegrationTests {
    @Autowired MockMvc mvc;
    @Autowired CadastrarRequisicao cadastrarRequisicao;
    @Autowired ConfirmarReserva confirmarReserva;
    @Autowired ConsultarRequisicoes consultarRequisicoes;
    @Autowired ProporAlocacao proporAlocacao;
    @Autowired BolsaHemoComponenteRepository bolsas;
    @Autowired RequisicaoRepository requisicoes;
    @Autowired JdbcTemplate jdbc;
    @Autowired UserRepository users;
    private Long usuarioId;

    @BeforeEach
    void limpar() {
        requisicoes.deleteAll();
        bolsas.deleteAll();
        users.deleteAll();
        usuarioId = users.saveAndFlush(new User("Solicitante", "solicitante@example.com")).getId();
    }

    private Long requisicao(int quantidade) {
        return cadastrarRequisicao.executar(new NovaRequisicao(usuarioId, "Hospital Aurora", CONCENTRADO_HEMACIAS,
            A_POSITIVO, quantidade)).id();
    }

    private void bolsa(String codigo, TipoComponente componente, TipoSanguineo tipo,
                       int dias, StatusBolsa status) {
        bolsas.saveAndFlush(new BolsaHemoComponente(codigo, componente, tipo,
            LocalDate.now().plusDays(dias), status));
    }

    private void bolsa(String codigo, int dias) {
        bolsa(codigo, CONCENTRADO_HEMACIAS, A_POSITIVO, dias, DISPONIVEL);
    }

    private String url(Long id) { return "/api/v1/requisicoes/" + id; }

    @Test
    void propostaFiltraAntesDoFefoSemReservar() throws Exception {
        Long id = requisicao(2);
        bolsa("B103", 5);
        bolsa("B102", 2);
        bolsa("B101", CONCENTRADO_HEMACIAS, O_NEGATIVO, 1, DISPONIVEL);
        bolsa("INCOMPATIVEL", CONCENTRADO_HEMACIAS, B_POSITIVO, 0, DISPONIVEL);
        bolsa("RESERVADA", CONCENTRADO_HEMACIAS, A_POSITIVO, 0, RESERVADA);
        bolsa("BLOQUEADA", CONCENTRADO_HEMACIAS, A_POSITIVO, 0, INDISPONIVEL);
        bolsa("PLASMA", PLASMA, A_POSITIVO, 0, DISPONIVEL);
        bolsa("VENCIDA", 0);
        jdbc.update("update bolsa_hemo_componente set validade = ? where codigo = ?",
            LocalDate.now().minusDays(1), "VENCIDA");
        mvc.perform(get(url(id) + "/proposta-alocacao"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.bolsas[0].codigo").value("B101"))
            .andExpect(jsonPath("$.bolsas[1].codigo").value("B102"))
            .andExpect(jsonPath("$.faltantes").value(0));
        assertEquals(DISPONIVEL, bolsas.findById("B101").orElseThrow().getStatus());
        assertEquals(StatusRequisicao.PENDENTE_ALOCACAO, consultarRequisicoes.porId(id).status());
    }

    @Test
    void desempataPorCodigoEAceitaValidadeHoje() {
        Long id = requisicao(1);
        bolsa("B2", 0); bolsa("B1", 0);
        assertEquals("B1", proporAlocacao.executar(id).bolsas().get(0).codigo());
    }

    @Test
    void informaFaltantesInclusiveEstoqueVazio() throws Exception {
        Long id = requisicao(2);
        mvc.perform(get(url(id) + "/proposta-alocacao"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.faltantes").value(2));
        bolsa("B1", 1);
        mvc.perform(get(url(id) + "/proposta-alocacao"))
            .andExpect(jsonPath("$.selecionadas").value(1))
            .andExpect(jsonPath("$.faltantes").value(1));
    }

    @Test
    void confirmaEPersisteVinculoEStatus() throws Exception {
        Long id = requisicao(2);
        bolsa("B101", 1); bolsa("B102", 2);
        mvc.perform(post(url(id) + "/reserva").with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf()).contentType(MediaType.APPLICATION_JSON)
            .content("{\"codigosBolsas\":[\"B101\",\"B102\"]}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("ALOCADA"));
        assertEquals(RESERVADA, bolsas.findById("B101").orElseThrow().getStatus());
        mvc.perform(get(url(id))).andExpect(jsonPath("$.codigosBolsas.length()").value(2));
        mvc.perform(get(url(id) + "/proposta-alocacao")).andExpect(status().isConflict());
        mvc.perform(post(url(id) + "/reserva").with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf()).contentType(MediaType.APPLICATION_JSON)
            .content("{\"codigosBolsas\":[\"B101\",\"B102\"]}"))
            .andExpect(status().isConflict());
    }

    @Test
    void revalidaPropostaAntigaSemReservarParcialmente() throws Exception {
        Long primeira = requisicao(2), segunda = requisicao(1);
        bolsa("B1", 1); bolsa("B2", 2);
        assertEquals(2, proporAlocacao.executar(primeira).selecionadas());
        confirmarReserva.executar(segunda, new ConfirmacaoReserva(List.of("B2")));
        mvc.perform(post(url(primeira) + "/reserva").with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf()).contentType(MediaType.APPLICATION_JSON)
            .content("{\"codigosBolsas\":[\"B1\",\"B2\"]}"))
            .andExpect(status().isConflict());
        assertEquals(DISPONIVEL, bolsas.findById("B1").orElseThrow().getStatus());
        assertEquals(StatusRequisicao.PENDENTE_ALOCACAO, consultarRequisicoes.porId(primeira).status());
    }

    @Test
    void rejeitaQuantidadeIncorretaDuplicatasECamposInvalidos() throws Exception {
        Long id = requisicao(2);
        for (String json : List.of("{}", "{\"codigosBolsas\":[]}",
                "{\"codigosBolsas\":[\"B1\"]}",
                "{\"codigosBolsas\":[\"B1\",\"B1\"]}",
                "{\"codigosBolsas\":[\"B1\",\" \"]}")) {
            mvc.perform(post(url(id) + "/reserva").with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf()).contentType(MediaType.APPLICATION_JSON)
                .content(json)).andExpect(status().isBadRequest());
        }
        mvc.perform(post("/api/v1/requisicoes").with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf()).contentType(MediaType.APPLICATION_JSON)
            .content("{\"hospital\":\" \" ,\"quantidade\":0}"))
            .andExpect(status().isBadRequest());
    }

    @Test
    void retorna404ParaRequisicaoOuBolsaInexistente() throws Exception {
        mvc.perform(get(url(99999L) + "/proposta-alocacao")).andExpect(status().isNotFound());
        Long id = requisicao(1);
        mvc.perform(post(url(id) + "/reserva").with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf()).contentType(MediaType.APPLICATION_JSON)
            .content("{\"codigosBolsas\":[\"AUSENTE\"]}"))
            .andExpect(status().isNotFound());
    }

    @Test
    void rejeitaBolsaIncompativelNaConfirmacao() throws Exception {
        Long id = requisicao(1);
        bolsa("B1", CONCENTRADO_HEMACIAS, B_POSITIVO, 1, DISPONIVEL);
        mvc.perform(post(url(id) + "/reserva").with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf()).contentType(MediaType.APPLICATION_JSON)
            .content("{\"codigosBolsas\":[\"B1\"]}"))
            .andExpect(status().isConflict());
        assertEquals(DISPONIVEL, bolsas.findById("B1").orElseThrow().getStatus());
    }

    @Test
    void revalidaVencimentoNaConfirmacao() throws Exception {
        Long id = requisicao(1); bolsa("B1", 0);
        assertEquals(1, proporAlocacao.executar(id).selecionadas());
        jdbc.update("update bolsa_hemo_componente set validade = ? where codigo = ?",
            LocalDate.now().minusDays(1), "B1");
        mvc.perform(post(url(id) + "/reserva").with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf()).contentType(MediaType.APPLICATION_JSON)
            .content("{\"codigosBolsas\":[\"B1\"]}"))
            .andExpect(status().isConflict());
    }

    @Test
    void criaRequisicaoPelaApiComLocation() throws Exception {
        mvc.perform(post("/api/v1/requisicoes").with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf()).contentType(MediaType.APPLICATION_JSON)
            .content("{\"usuarioId\":" + usuarioId + ",\"hospital\":\"Aurora\",\"componente\":\"CONCENTRADO_HEMACIAS\","
                + "\"tipoSanguineo\":\"A_POSITIVO\",\"quantidade\":2}"))
            .andExpect(status().isCreated()).andExpect(header().exists("Location"))
            .andExpect(jsonPath("$.status").value("PENDENTE_ALOCACAO"));
    }

    @Test
    void duasRequisicoesConcorrentesNaoReservamAMesmaBolsa() throws Exception {
        Long r1 = requisicao(1), r2 = requisicao(1); bolsa("B1", 1);
        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch inicio = new CountDownLatch(1);
        try {
            Future<Integer> primeira = executor.submit(() -> tentarReserva(r1, inicio));
            Future<Integer> segunda = executor.submit(() -> tentarReserva(r2, inicio));
            inicio.countDown();
            List<Integer> resultados = List.of(primeira.get(10, TimeUnit.SECONDS),
                segunda.get(10, TimeUnit.SECONDS)).stream().sorted().toList();
            assertEquals(List.of(200, 409), resultados);
            assertEquals(1, jdbc.queryForObject("select count(*) from requisicao_bolsa", Integer.class));
        } finally { executor.shutdownNow(); }
    }

    private int tentarReserva(Long id, CountDownLatch inicio) throws InterruptedException {
        inicio.await();
        try {
            confirmarReserva.executar(id, new ConfirmacaoReserva(List.of("B1")));
            return 200;
        } catch (RegraDeNegocioException erro) { return 409; }
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "{\"hospital\":\" \"}",
        "{\"hospital\":null}",
        "{\"componente\":null}",
        "{\"tipoSanguineo\":null}",
        "{\"quantidade\":0}",
        "{\"quantidade\":-1}",
        "{\"quantidade\":1001}"
    })
    void rejeitaCadaCampoInvalidoDaRequisicaoSemPersistir(String alteracao) throws Exception {
        // Sobrepõe um único campo de uma entrada válida, isolando cada restrição.
        var campos = new java.util.LinkedHashMap<String, Object>();
        campos.put("usuarioId", usuarioId);
        campos.put("hospital", "Hospital Aurora");
        campos.put("componente", "CONCENTRADO_HEMACIAS");
        campos.put("tipoSanguineo", "A_POSITIVO");
        campos.put("quantidade", 1);
        var mapper = new tools.jackson.databind.ObjectMapper();
        campos.putAll(mapper.readValue(alteracao,
            new tools.jackson.core.type.TypeReference<java.util.Map<String, Object>>() {}));
        mvc.perform(post("/api/v1/requisicoes").with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf()).contentType(MediaType.APPLICATION_JSON)
            .content(mapper.writeValueAsString(campos))).andExpect(status().isBadRequest());
        assertEquals(0, requisicoes.count());
    }

    @Test
    void aceitaLimitesDeHospitalEQuantidadeERejeitaHospitalExcedente() throws Exception {
        String json = "{\"usuarioId\":" + usuarioId + ",\"hospital\":\"%s\",\"componente\":\"PLASMA\","
            + "\"tipoSanguineo\":\"O_NEGATIVO\",\"quantidade\":1000}";
        mvc.perform(post("/api/v1/requisicoes").with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf()).contentType(MediaType.APPLICATION_JSON)
            .content(json.formatted("H".repeat(200)))).andExpect(status().isCreated())
            .andExpect(jsonPath("$.quantidade").value(1000));
        mvc.perform(post("/api/v1/requisicoes").with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf()).contentType(MediaType.APPLICATION_JSON)
            .content(json.formatted("H".repeat(201)))).andExpect(status().isBadRequest());
        assertEquals(1, requisicoes.count());
    }

    @Test
    void requisicaoInexistenteRetorna404EmTodosOsFluxos() throws Exception {
        mvc.perform(get(url(Long.MAX_VALUE))).andExpect(status().isNotFound())
            .andExpect(jsonPath("$.erro").value("Requisição não encontrada"));
        mvc.perform(post(url(Long.MAX_VALUE) + "/reserva").with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf()).contentType(MediaType.APPLICATION_JSON)
            .content("{\"codigosBolsas\":[\"B1\"]}"))
            .andExpect(status().isNotFound());
    }

    @Test
    void loteComBolsaDeOutroComponenteNaoReservaNenhuma() throws Exception {
        Long id = requisicao(2);
        bolsa("B1", 1);
        bolsa("B2", PLASMA, A_POSITIVO, 1, DISPONIVEL);
        mvc.perform(post(url(id) + "/reserva").with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf()).contentType(MediaType.APPLICATION_JSON)
            .content("{\"codigosBolsas\":[\"B1\",\"B2\"]}"))
            .andExpect(status().isConflict());
        assertEquals(DISPONIVEL, bolsas.findById("B1").orElseThrow().getStatus());
        assertEquals(DISPONIVEL, bolsas.findById("B2").orElseThrow().getStatus());
        assertTrue(consultarRequisicoes.porId(id).codigosBolsas().isEmpty());
    }

    @Test
    void loteComBolsaAusenteNaoReservaAsExistentes() throws Exception {
        Long id = requisicao(2);
        bolsa("B1", 1);
        mvc.perform(post(url(id) + "/reserva").with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf()).contentType(MediaType.APPLICATION_JSON)
            .content("{\"codigosBolsas\":[\"B1\",\"AUSENTE\"]}"))
            .andExpect(status().isNotFound());
        assertEquals(DISPONIVEL, bolsas.findById("B1").orElseThrow().getStatus());
        assertEquals(StatusRequisicao.PENDENTE_ALOCACAO, consultarRequisicoes.porId(id).status());
    }

    @Test
    void confirmacoesConcorrentesDaMesmaRequisicaoSaoSerializadas() throws Exception {
        Long id = requisicao(1);
        bolsa("B1", 1);
        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch inicio = new CountDownLatch(1);
        try {
            Future<Integer> primeira = executor.submit(() -> tentarReserva(id, inicio));
            Future<Integer> segunda = executor.submit(() -> tentarReserva(id, inicio));
            inicio.countDown();
            assertEquals(List.of(200, 409), List.of(primeira.get(10, TimeUnit.SECONDS),
                segunda.get(10, TimeUnit.SECONDS)).stream().sorted().toList());
            assertEquals(List.of("B1"), consultarRequisicoes.porId(id).codigosBolsas());
        } finally {
            executor.shutdownNow();
        }
    }
}
