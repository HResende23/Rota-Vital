package br.com.rotavital.controller;

import java.security.Principal;
import java.util.Comparator;
import java.util.List;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import br.com.rotavital.alocacao.aplicacao.*;
import br.com.rotavital.alocacao.dominio.DadoInvalidoException;
import br.com.rotavital.alocacao.dominio.RecursoNaoEncontradoException;
import br.com.rotavital.alocacao.dominio.RegraDeNegocioException;
import br.com.rotavital.alocacao.dominio.StatusBolsa;
import br.com.rotavital.alocacao.dominio.StatusRequisicao;
import br.com.rotavital.alocacao.dominio.TipoComponente;
import br.com.rotavital.alocacao.dominio.TipoSanguineo;
import br.com.rotavital.dto.NovaBolsaForm;
import br.com.rotavital.dto.RequisicaoForm;
import br.com.rotavital.service.MonitoramentoService;

/**
 * Telas de estoque, requisição e alocação. Chamam os mesmos casos de uso da API; os
 * erros do domínio viram mensagens na tela. Os dados comuns vêm de {@link TelasModel}.
 */
@Controller
public class TelasController {
    private final ConsultarEstoque consultarEstoque;
    private final CadastrarBolsa cadastrarBolsa;
    private final CadastrarRequisicao cadastrarRequisicao;
    private final ConsultarRequisicoes consultarRequisicoes;
    private final ProporAlocacao proporAlocacao;
    private final ConfirmarReserva confirmarReserva;
    private final MonitoramentoService monitoramento;
    private final UsuarioDaSessao sessao;

    public TelasController(ConsultarEstoque consultarEstoque, CadastrarBolsa cadastrarBolsa,
                           CadastrarRequisicao cadastrarRequisicao,
                           ConsultarRequisicoes consultarRequisicoes, ProporAlocacao proporAlocacao,
                           ConfirmarReserva confirmarReserva, MonitoramentoService monitoramento,
                           UsuarioDaSessao sessao) {
        this.consultarEstoque = consultarEstoque;
        this.cadastrarBolsa = cadastrarBolsa;
        this.cadastrarRequisicao = cadastrarRequisicao;
        this.consultarRequisicoes = consultarRequisicoes;
        this.proporAlocacao = proporAlocacao;
        this.confirmarReserva = confirmarReserva;
        this.monitoramento = monitoramento;
        this.sessao = sessao;
    }

    @GetMapping({"/estoque", "/index.html"})
    public String estoque(Model model, @RequestParam(required = false) TipoComponente componente,
                           @RequestParam(required = false) TipoSanguineo tipo) {
        List<BolsaResposta> todas = consultarEstoque.executar();
        model.addAttribute("bolsas", todas.stream()
            .filter(b -> componente == null || b.componente() == componente)
            .filter(b -> tipo == null || b.tipoSanguineo() == tipo)
            .sorted(Comparator.comparing(BolsaResposta::validade).thenComparing(BolsaResposta::codigo))
            .toList());
        model.addAttribute("disponiveis", todas.stream().filter(BolsaResposta::disponivel).count());
        model.addAttribute("reservadas", todas.stream().filter(b -> b.status() == StatusBolsa.RESERVADA).count());
        model.addAttribute("bloqueadas", todas.stream()
            .filter(b -> b.status() == StatusBolsa.INDISPONIVEL || b.vencida()).count());
        model.addAttribute("filtroComponente", componente);
        model.addAttribute("filtroTipo", tipo);
        return "index";
    }

    @PostMapping("/bolsas")
    public String cadastrarBolsa(@Valid @ModelAttribute NovaBolsaForm dados, BindingResult erros,
                                 RedirectAttributes flash) {
        if (erros.hasErrors()) {
            flash.addFlashAttribute("erro", "Preencha os dados da bolsa e informe uma validade a partir de hoje.");
        } else {
            try {
                cadastrarBolsa.executar(new NovaBolsa(dados.codigo().strip(), dados.componente(),
                    dados.tipoSanguineo(), dados.validade(), StatusBolsa.DISPONIVEL));
                flash.addFlashAttribute("sucesso", "Bolsa cadastrada com sucesso.");
            } catch (DadoInvalidoException erro) {
                flash.addFlashAttribute("erro", erro.getMessage());
            }
        }
        return "redirect:/estoque";
    }

    @GetMapping({"/requisicao", "/requisicao.html"})
    public String requisicao(Model model, Principal principal) {
        model.addAttribute("requisicoes", consultarRequisicoes.doSolicitante(sessao.id(principal)));
        return "requisicao";
    }

    @PostMapping("/requisicoes")
    public String enviar(@Valid @ModelAttribute RequisicaoForm dados, BindingResult erros,
                          Principal principal, Model model, RedirectAttributes flash) {
        if (erros.hasErrors()) {
            model.addAttribute("erro", "Preencha todos os campos. A quantidade deve estar entre 1 e 1000.");
            model.addAttribute("dados", dados);
            return requisicao(model, principal);
        }
        var resposta = cadastrarRequisicao.executar(new NovaRequisicao(sessao.id(principal),
            dados.hospital(), dados.componente(), dados.tipoSanguineo(), dados.quantidade()));
        flash.addFlashAttribute("sucesso", "Requisição criada com sucesso.");
        return "redirect:/alocacao?requisicaoId=" + resposta.id();
    }

    @GetMapping({"/alocacao", "/alocacao.html"})
    public String alocacao(@RequestParam(required = false) Long requisicaoId,
                            Model model, Principal principal) {
        model.addAttribute("requisicoes", consultarRequisicoes.doSolicitante(sessao.id(principal)));
        if (requisicaoId != null) {
            var requisicao = doUsuario(requisicaoId, principal);
            model.addAttribute("requisicao", requisicao);
            if (requisicao.status() == StatusRequisicao.PENDENTE_ALOCACAO) {
                model.addAttribute("proposta", proporAlocacao.executar(requisicaoId));
            }
            monitoramento.daRequisicao(requisicaoId).ifPresent(r -> model.addAttribute("remessa", r));
        }
        return "alocacao";
    }

    @PostMapping("/alocacao/{id}/reserva")
    public String reservar(@PathVariable Long id,
                            @RequestParam(required = false) List<String> codigosBolsas,
                            Principal principal, RedirectAttributes flash) {
        doUsuario(id, principal);
        if (codigosBolsas == null || codigosBolsas.isEmpty()) {
            flash.addFlashAttribute("erro", "Selecione as bolsas.");
            return "redirect:/alocacao?requisicaoId=" + id;
        }
        try {
            confirmarReserva.executar(id, new ConfirmacaoReserva(codigosBolsas));
            flash.addFlashAttribute("sucesso",
                "Reserva confirmada. As bolsas foram reservadas e o monitoramento térmico da remessa começou.");
        } catch (DadoInvalidoException | RecursoNaoEncontradoException | RegraDeNegocioException erro) {
            flash.addFlashAttribute("erro", erro.getMessage());
        } catch (ResponseStatusException erro) {
            // Vem do monitoramento, que abre a remessa na mesma transação da reserva.
            flash.addFlashAttribute("erro", erro.getReason());
        }
        return "redirect:/alocacao?requisicaoId=" + id;
    }

    /** Abre a remessa de uma requisição alocada antes da existência do monitoramento. */
    @PostMapping("/alocacao/{id}/monitoramento")
    public String iniciarMonitoramento(@PathVariable Long id, Principal principal, RedirectAttributes flash) {
        doUsuario(id, principal);
        try {
            var remessa = monitoramento.iniciar(id);
            flash.addFlashAttribute("sucesso", "Monitoramento iniciado: remessa " + remessa.codigo() + " aberta.");
        } catch (ResponseStatusException erro) {
            flash.addFlashAttribute("erro", erro.getReason());
        }
        return "redirect:/alocacao?requisicaoId=" + id;
    }

    /** Requisição do usuário logado: 404 se não existir, 403 se for de outro usuário. */
    private RequisicaoResposta doUsuario(Long id, Principal principal) {
        try {
            var requisicao = consultarRequisicoes.porId(id);
            sessao.exigirDono(requisicao, principal);
            return requisicao;
        } catch (RecursoNaoEncontradoException erro) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, erro.getMessage());
        }
    }
}
