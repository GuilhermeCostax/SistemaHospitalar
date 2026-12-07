package br.com.hospital.controller;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import br.com.hospital.dto.SalaCirurgicaRequest;
import br.com.hospital.model.SalaCirurgica;
import br.com.hospital.service.SalaCirurgicaService;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/salas-cirurgicas")
public class SalaCirurgicaController {

    private final SalaCirurgicaService service;

    public SalaCirurgicaController(SalaCirurgicaService service) {
        this.service = service;
    }

    @GetMapping
    public List<SalaCirurgica> listar() {
        return service.listar();
    }

    // GET /salas-cirurgicas/disponiveis?data=2026-12-10&hora=08:00&duracaoMinutos=120
    @GetMapping("/disponiveis")
    public List<SalaCirurgica> listarDisponiveis(@RequestParam LocalDate data, @RequestParam LocalTime hora,
                                                 @RequestParam int duracaoMinutos) {
        return service.listarDisponiveis(data, hora, duracaoMinutos);
    }

    @GetMapping("/{id}")
    public SalaCirurgica buscar(@PathVariable Long id) {
        return service.buscar(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SalaCirurgica cadastrar(@Valid @RequestBody SalaCirurgicaRequest dados) {
        return service.cadastrar(dados);
    }

    @PutMapping("/{id}")
    public SalaCirurgica atualizar(@PathVariable Long id, @Valid @RequestBody SalaCirurgicaRequest dados) {
        return service.atualizar(id, dados);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remover(@PathVariable Long id) {
        service.remover(id);
    }
}
