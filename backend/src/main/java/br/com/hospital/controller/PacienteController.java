package br.com.hospital.controller;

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

import br.com.hospital.dto.FiltroAtendimento;
import br.com.hospital.dto.PacienteRequest;
import br.com.hospital.model.Atendimento;
import br.com.hospital.model.Paciente;
import br.com.hospital.pesquisa.OrdemAtendimento;
import br.com.hospital.service.AtendimentoService;
import br.com.hospital.service.PacienteService;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/pacientes")
public class PacienteController {

    private final PacienteService service;
    private final AtendimentoService atendimentoService;

    public PacienteController(PacienteService service, AtendimentoService atendimentoService) {
        this.service = service;
        this.atendimentoService = atendimentoService;
    }

    // todos os atendimentos do paciente (consultas, emergencias e cirurgias), aceitando os demais filtros
    @GetMapping("/{id}/atendimentos")
    public List<Atendimento> atendimentos(@PathVariable Long id, FiltroAtendimento filtro,
                                          @RequestParam(defaultValue = "DATA") OrdemAtendimento ordenarPor) {
        service.buscar(id); // 404 se o paciente nao existir
        return atendimentoService.listar(filtro.comPaciente(id), ordenarPor);
    }

    @GetMapping
    public List<Paciente> listar() {
        return service.listar();
    }

    @GetMapping("/{id}")
    public Paciente buscar(@PathVariable Long id) {
        return service.buscar(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Paciente cadastrar(@Valid @RequestBody PacienteRequest dados) {
        return service.cadastrar(dados);
    }

    @PutMapping("/{id}")
    public Paciente atualizar(@PathVariable Long id, @Valid @RequestBody PacienteRequest dados) {
        return service.atualizar(id, dados);
    }

    // so remove pacientes sem historico de atendimentos
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remover(@PathVariable Long id) {
        service.remover(id);
    }
}
