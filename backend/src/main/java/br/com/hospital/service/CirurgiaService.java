package br.com.hospital.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.hospital.repository.Repositorio;
import br.com.hospital.dto.CirurgiaRequest;
import br.com.hospital.dto.FiltroAtendimento;
import br.com.hospital.pesquisa.OrdemAtendimento;
import br.com.hospital.pesquisa.Pesquisa;
import br.com.hospital.exception.NaoEncontradoException;
import br.com.hospital.model.Cirurgiao;
import br.com.hospital.model.Paciente;
import br.com.hospital.model.ProcedimentoCirurgico;
import br.com.hospital.model.SalaCirurgica;

@Service
@Transactional
public class CirurgiaService {

    private final Repositorio<ProcedimentoCirurgico> repository;
    private final PacienteService pacienteService;
    private final ProfissionalService profissionalService;
    private final SalaCirurgicaService salaService;
    private final AgendaService agendaService;

    public CirurgiaService(Repositorio<ProcedimentoCirurgico> repository, PacienteService pacienteService,
                           ProfissionalService profissionalService, SalaCirurgicaService salaService,
                           AgendaService agendaService) {
        this.repository = repository;
        this.pacienteService = pacienteService;
        this.profissionalService = profissionalService;
        this.salaService = salaService;
        this.agendaService = agendaService;
    }

    public List<ProcedimentoCirurgico> listar(FiltroAtendimento filtro, Long salaId, OrdemAtendimento ordem) {
        return Pesquisa.em(repository.listar())
                .filtrar(filtro.criterio())
                .filtrarSeInformado(salaId, id -> (ProcedimentoCirurgico p) -> p.getSala().getId().equals(id))
                .ordenar(ordem.comparador())
                .listar();
    }

    public ProcedimentoCirurgico buscar(Long id) {
        return repository.buscarPorId(id)
                .orElseThrow(() -> new NaoEncontradoException("Procedimento cirúrgico " + id + " não encontrado."));
    }

    public ProcedimentoCirurgico agendar(CirurgiaRequest dados) {
        Paciente paciente = pacienteService.buscar(dados.pacienteId());
        Cirurgiao cirurgiao = profissionalService.buscarCirurgiao(dados.cirurgiaoId());

        SalaCirurgica sala = salaService.buscar(dados.salaId());

        ProcedimentoCirurgico procedimento = new ProcedimentoCirurgico(paciente, cirurgiao, sala,
                dados.dataPrevista(), dados.horaPrevista(), dados.duracaoMinutos(), dados.descricao(),
                dados.tipo(), dados.observacoesPreOperatorias());
        procedimento.validarCondicoes();

        // cirurgiao, paciente e sala precisam estar livres durante todo o periodo
        agendaService.validarAgendamento(procedimento);

        repository.salvar(procedimento);
        cirurgiao.registrarProcedimento(procedimento);
        return procedimento;
    }

    public ProcedimentoCirurgico iniciar(Long id) {
        ProcedimentoCirurgico procedimento = buscar(id);
        procedimento.iniciar();
        return procedimento;
    }

    public ProcedimentoCirurgico concluir(Long id) {
        ProcedimentoCirurgico procedimento = buscar(id);
        procedimento.concluir();
        return procedimento;
    }

    public ProcedimentoCirurgico cancelar(Long id) {
        ProcedimentoCirurgico procedimento = buscar(id);
        procedimento.cancelar();
        return procedimento;
    }

    public ProcedimentoCirurgico registrarPosOperatorio(Long id, String texto) {
        ProcedimentoCirurgico procedimento = buscar(id);
        procedimento.registrarPosOperatorio(texto);
        return procedimento;
    }
}
