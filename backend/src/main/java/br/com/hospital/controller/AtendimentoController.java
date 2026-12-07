package br.com.hospital.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import br.com.hospital.dto.FiltroAtendimento;
import br.com.hospital.model.Atendimento;
import br.com.hospital.pesquisa.OrdemAtendimento;
import br.com.hospital.service.AtendimentoService;

/** Consulta de atendimentos de todas as modalidades com filtros combinaveis. */
@RestController
@RequestMapping("/atendimentos")
public class AtendimentoController {

    private final AtendimentoService service;

    public AtendimentoController(AtendimentoService service) {
        this.service = service;
    }

    // GET /atendimentos?pacienteId=&profissionalId=&situacao=&modalidade=&de=&ate=&ordenarPor=DATA
    @GetMapping
    public List<Atendimento> listar(FiltroAtendimento filtro,
                                    @RequestParam(defaultValue = "DATA") OrdemAtendimento ordenarPor) {
        return service.listar(filtro, ordenarPor);
    }
}
