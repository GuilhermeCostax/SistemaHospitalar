package br.com.hospital.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.hospital.dto.EmergenciaRequest;
import br.com.hospital.enums.PrioridadeEmergencia;
import br.com.hospital.enums.StatusEmergencia;
import br.com.hospital.exception.NaoEncontradoException;
import br.com.hospital.model.AtendimentoEmergencia;
import br.com.hospital.pesquisa.OrdemEmergencia;
import br.com.hospital.pesquisa.Pesquisa;
import br.com.hospital.repository.Repositorio;

@Service
@Transactional
public class EmergenciaService {

    private final Repositorio<AtendimentoEmergencia> repository;
    private final PacienteService pacienteService;
    private final ProfissionalService profissionalService;

    public EmergenciaService(Repositorio<AtendimentoEmergencia> repository, PacienteService pacienteService,
                             ProfissionalService profissionalService) {
        this.repository = repository;
        this.pacienteService = pacienteService;
        this.profissionalService = profissionalService;
    }

    /** Filtros opcionais; a ordem vem de fora (PRIORIDADE: mais grave primeiro, empate por chegada). */
    public List<AtendimentoEmergencia> listar(StatusEmergencia status, PrioridadeEmergencia prioridade,
                                              OrdemEmergencia ordem) {
        return Pesquisa.em(repository.listar())
                .filtrarSeInformado(status, s -> (AtendimentoEmergencia e) -> e.getStatus() == s)
                .filtrarSeInformado(prioridade, p -> (AtendimentoEmergencia e) -> e.getPrioridade() == p)
                .ordenar(ordem.comparador())
                .listar();
    }

    public AtendimentoEmergencia buscar(Long id) {
        return repository.buscarPorId(id)
                .orElseThrow(() -> new NaoEncontradoException("Atendimento de emergência " + id + " não encontrado."));
    }

    public AtendimentoEmergencia registrar(EmergenciaRequest dados) {
        AtendimentoEmergencia emergencia = new AtendimentoEmergencia(
                pacienteService.buscar(dados.pacienteId()), dados.prioridade(), dados.queixa());
        emergencia.validarCondicoes();
        return repository.salvar(emergencia);
    }

    public AtendimentoEmergencia iniciar(Long id, Long medicoId) {
        AtendimentoEmergencia emergencia = buscar(id);
        emergencia.iniciar(profissionalService.buscar(medicoId));
        return repository.salvar(emergencia);
    }

    public AtendimentoEmergencia concluir(Long id) {
        AtendimentoEmergencia emergencia = buscar(id);
        emergencia.concluir();
        return repository.salvar(emergencia);
    }
}
