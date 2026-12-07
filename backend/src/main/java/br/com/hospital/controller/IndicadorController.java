package br.com.hospital.controller;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import br.com.hospital.dto.FiltroAtendimento;
import br.com.hospital.dto.Indicadores.AtendimentosDoProfissional;
import br.com.hospital.dto.Indicadores.OcupacaoQuartos;
import br.com.hospital.dto.Indicadores.Painel;
import br.com.hospital.dto.Indicadores.QuantidadeNoPeriodo;
import br.com.hospital.service.IndicadorService;

@RestController
@RequestMapping("/indicadores")
public class IndicadorController {

    private final IndicadorService service;

    public IndicadorController(IndicadorService service) {
        this.service = service;
    }

    // GET /indicadores?de=2026-12-01&ate=2026-12-31
    @GetMapping
    public Painel painel(@RequestParam(required = false) LocalDate de,
                         @RequestParam(required = false) LocalDate ate) {
        return service.painel(de, ate);
    }

    @GetMapping("/consultas-realizadas")
    public QuantidadeNoPeriodo consultasRealizadas(@RequestParam(required = false) LocalDate de,
                                                   @RequestParam(required = false) LocalDate ate) {
        return service.consultasRealizadas(de, ate);
    }

    // aceita os mesmos filtros de /atendimentos (pacienteId, profissionalId, situacao, de, ate...)
    @GetMapping("/atendimentos-por-modalidade")
    public Map<String, Long> atendimentosPorModalidade(FiltroAtendimento filtro) {
        return service.atendimentosPorModalidade(filtro);
    }

    @GetMapping("/quartos")
    public OcupacaoQuartos quartos() {
        return service.ocupacaoQuartos();
    }

    @GetMapping("/atendimentos-por-profissional")
    public List<AtendimentosDoProfissional> atendimentosPorProfissional(FiltroAtendimento filtro) {
        return service.atendimentosPorProfissional(filtro);
    }
}
