package br.com.rotavital.alocacao.adaptadores.web;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import jakarta.validation.Valid;
import br.com.rotavital.alocacao.aplicacao.BolsaResposta;
import br.com.rotavital.alocacao.aplicacao.CadastrarBolsa;
import br.com.rotavital.alocacao.aplicacao.ConsultarEstoque;

/** Adaptador web do estoque. A entidade não é mais exposta: entra um DTO e sai uma resposta. */
@RestController
@RequestMapping("/api/v1/bolsas")
public class EstoqueController {
    private final ConsultarEstoque consultarEstoque;
    private final CadastrarBolsa cadastrarBolsa;

    public EstoqueController(ConsultarEstoque consultarEstoque, CadastrarBolsa cadastrarBolsa) {
        this.consultarEstoque = consultarEstoque;
        this.cadastrarBolsa = cadastrarBolsa;
    }

    @GetMapping
    public List<BolsaResposta> listarTodas() {
        return consultarEstoque.executar();
    }

    @PostMapping
    public ResponseEntity<BolsaResposta> cadastrar(@Valid @RequestBody NovaBolsaRequest dados) {
        return ResponseEntity.status(HttpStatus.CREATED).body(cadastrarBolsa.executar(dados.paraComando()));
    }
}
