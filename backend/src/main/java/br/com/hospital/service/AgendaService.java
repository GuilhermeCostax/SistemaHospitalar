package br.com.hospital.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.Stream;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.hospital.repository.Repositorio;
import br.com.hospital.model.Consulta;
import br.com.hospital.exception.AtendimentoIndisponivelException;
import br.com.hospital.model.Atendimento;
import br.com.hospital.model.ProcedimentoCirurgico;

/**
 * Agenda unica do hospital: junta consultas e procedimentos cirurgicos que ainda
 * reservam horario e verifica conflitos de periodo entre eles. Como olha para as
 * duas modalidades, um paciente com cirurgia das 08:00 as 10:00 nao consegue
 * marcar consulta as 09:00, por exemplo.
 */
@Service
@Transactional
public class AgendaService {

    /** Regras aplicadas a cada par (novo, existente) cujos periodos se sobrepoem. */
    private static final List<RegraConflito> REGRAS = List.of(
            RegraConflito.mesmoProfissional(),
            RegraConflito.mesmoPaciente(),
            RegraConflito.mesmaSalaCirurgica());

    private final Repositorio<Consulta> consultaRepository;
    private final Repositorio<ProcedimentoCirurgico> cirurgiaRepository;

    public AgendaService(Repositorio<Consulta> consultaRepository, Repositorio<ProcedimentoCirurgico> cirurgiaRepository) {
        this.consultaRepository = consultaRepository;
        this.cirurgiaRepository = cirurgiaRepository;
    }

    public void validarAgendamento(Atendimento novo) {
        validarAgendamento(novo, null);
    }

    /**
     * Lanca RegraNegocioException com a primeira regra violada.
     * @param ignorado atendimento que nao entra na comparacao (ex: a consulta que esta sendo remarcada)
     */
    public void validarAgendamento(Atendimento novo, Atendimento ignorado) {
        Optional<String> conflito = atendimentosQueOcupamAgenda()
                .filter(existente -> existente != novo && existente != ignorado)
                .filter(novo::sobrepoe)
                .flatMap(existente -> REGRAS.stream()
                        .map(regra -> regra.verificar(novo, existente))
                        .flatMap(Optional::stream))
                .findFirst();
        conflito.ifPresent(mensagem -> {
            throw new AtendimentoIndisponivelException(mensagem);
        });
    }

    public boolean profissionalLivre(Long profissionalId, LocalDateTime inicio, LocalDateTime fim) {
        return livre(a -> a.profissionalResponsavel() != null
                && Objects.equals(a.profissionalResponsavel().getId(), profissionalId), inicio, fim);
    }

    public boolean salaLivre(Long salaId, LocalDateTime inicio, LocalDateTime fim) {
        return livre(a -> a instanceof ProcedimentoCirurgico p
                && Objects.equals(p.getSala().getId(), salaId), inicio, fim);
    }

    private boolean livre(Predicate<Atendimento> usaORecurso, LocalDateTime inicio, LocalDateTime fim) {
        return atendimentosQueOcupamAgenda()
                .filter(usaORecurso)
                .noneMatch(a -> a.sobrepoe(inicio, fim));
    }

    private Stream<Atendimento> atendimentosQueOcupamAgenda() {
        return Stream.<Atendimento>concat(consultaRepository.listar().stream(), cirurgiaRepository.listar().stream())
                .filter(Atendimento::ocupaAgenda);
    }
}
