package br.com.hospital.service;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.hospital.repository.Repositorio;
import br.com.hospital.dto.ConsultaRequest;
import br.com.hospital.dto.EncaminhamentoRequest;
import br.com.hospital.dto.FiltroAtendimento;
import br.com.hospital.pesquisa.OrdemAtendimento;
import br.com.hospital.pesquisa.Pesquisa;
import br.com.hospital.enums.SituacaoConsulta;
import br.com.hospital.exception.NaoEncontradoException;
import br.com.hospital.exception.RegraNegocioException;
import br.com.hospital.model.ClinicoGeral;
import br.com.hospital.model.Consulta;
import br.com.hospital.model.ConsultaEspecializada;
import br.com.hospital.model.ConsultaRotina;
import br.com.hospital.model.Paciente;
import br.com.hospital.model.Profissional;

@Service
@Transactional
public class ConsultaService {

    private final Repositorio<Consulta> repository;
    private final PacienteService pacienteService;
    private final ProfissionalService profissionalService;
    private final AgendaService agendaService;

    public ConsultaService(Repositorio<Consulta> repository, PacienteService pacienteService,
                           ProfissionalService profissionalService, AgendaService agendaService) {
        this.repository = repository;
        this.pacienteService = pacienteService;
        this.profissionalService = profissionalService;
        this.agendaService = agendaService;
    }

    public List<Consulta> listar(FiltroAtendimento filtro, OrdemAtendimento ordem) {
        return Pesquisa.em(repository.listar())
                .filtrar(filtro.criterio())
                .ordenar(ordem.comparador())
                .listar();
    }

    public Consulta buscar(Long id) {
        return repository.buscarPorId(id)
                .orElseThrow(() -> new NaoEncontradoException("Consulta " + id + " não encontrada."));
    }

    public Consulta agendar(ConsultaRequest dados) {
        Paciente paciente = pacienteService.buscar(dados.pacienteId());
        Profissional medico = profissionalService.buscar(dados.medicoId());

        Consulta consulta;
        if (dados.tipo() == br.com.hospital.enums.TipoConsulta.ROTINA) {
            consulta = new ConsultaRotina(paciente, medico, dados.data(), dados.hora(), dados.motivo());
        } else {
            consulta = new ConsultaEspecializada(paciente, medico, dados.data(), dados.hora(),
                    dados.motivo(), dados.especialidade());
        }
        return salvarSeValida(consulta);
    }

    public Consulta mudarSituacao(Long id, SituacaoConsulta nova) {
        Consulta consulta = buscar(id);
        consulta.mudarSituacao(nova);
        return repository.salvar(consulta);
    }

    public Consulta registrarObservacoes(Long id, String observacoes) {
        Consulta consulta = buscar(id);
        consulta.registrarObservacoes(observacoes);
        return repository.salvar(consulta);
    }

    /** O clinico geral encaminha o paciente para um especialista, gerando uma consulta especializada. */
    public Consulta encaminhar(Long consultaId, EncaminhamentoRequest dados) {
        Consulta origem = buscar(consultaId);
        if (!(origem.getMedico() instanceof ClinicoGeral)) {
            throw new RegraNegocioException("Somente consultas de um clínico geral podem gerar encaminhamento.");
        }
        if (origem.getSituacao() != SituacaoConsulta.EM_ATENDIMENTO
                && origem.getSituacao() != SituacaoConsulta.CONCLUIDA) {
            throw new RegraNegocioException("O encaminhamento só pode ser feito durante ou depois da consulta.");
        }
        Profissional especialista = profissionalService.buscar(dados.medicoId());
        String motivo = (dados.motivo() == null || dados.motivo().isBlank())
                ? "Encaminhamento da consulta " + origem.getId()
                : dados.motivo();

        Consulta nova = new ConsultaEspecializada(origem.getPaciente(), especialista, dados.data(),
                dados.hora(), motivo, dados.especialidade());
        return salvarSeValida(nova);
    }

    /**
     * Remarca a consulta criando um novo agendamento. A original fica cancelada
     * (se ainda estava ativa) e as duas ficam ligadas pelos ids.
     */
    public Consulta remarcar(Long id, LocalDate novaData, LocalTime novaHora) {
        Consulta origem = buscar(id);
        Consulta nova = origem.remarcar(novaData, novaHora);
        // a consulta original vai ser cancelada, entao nao conta como conflito
        salvarSeValida(nova, origem);
        origem.confirmarRemarcacao(nova);
        repository.salvar(origem);
        return nova;
    }

    private Consulta salvarSeValida(Consulta consulta) {
        return salvarSeValida(consulta, null);
    }

    // aplica a validacao da modalidade (inclusive a compatibilidade de especialidade)
    // e verifica na agenda se medico e paciente estao livres no periodo
    private Consulta salvarSeValida(Consulta consulta, Consulta ignorada) {
        consulta.validarCondicoes();
        agendaService.validarAgendamento(consulta, ignorada);
        return repository.salvar(consulta);
    }
}
