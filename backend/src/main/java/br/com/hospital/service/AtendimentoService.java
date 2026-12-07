package br.com.hospital.service;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.hospital.model.ProcedimentoCirurgico;
import br.com.hospital.model.Consulta;
import br.com.hospital.repository.Repositorio;
import br.com.hospital.model.AtendimentoEmergencia;
import br.com.hospital.dto.FiltroAtendimento;
import br.com.hospital.model.Atendimento;
import br.com.hospital.pesquisa.OrdemAtendimento;
import br.com.hospital.pesquisa.Pesquisa;

/** Visao unica de todos os atendimentos: consultas, emergencias e procedimentos cirurgicos. */
@Service
@Transactional
public class AtendimentoService {

    private final Repositorio<Consulta> consultaRepository;
    private final Repositorio<AtendimentoEmergencia> emergenciaRepository;
    private final Repositorio<ProcedimentoCirurgico> cirurgiaRepository;

    public AtendimentoService(Repositorio<Consulta> consultaRepository, Repositorio<AtendimentoEmergencia> emergenciaRepository,
                              Repositorio<ProcedimentoCirurgico> cirurgiaRepository) {
        this.consultaRepository = consultaRepository;
        this.emergenciaRepository = emergenciaRepository;
        this.cirurgiaRepository = cirurgiaRepository;
    }

    public List<Atendimento> todos() {
        List<Atendimento> todos = new ArrayList<>(consultaRepository.listar());
        todos.addAll(emergenciaRepository.listar());
        todos.addAll(cirurgiaRepository.listar());
        return todos;
    }

    public List<Atendimento> listar(FiltroAtendimento filtro, OrdemAtendimento ordem) {
        return Pesquisa.em(todos())
                .filtrar(filtro.criterio())
                .ordenar(ordem.comparador())
                .listar();
    }
}
