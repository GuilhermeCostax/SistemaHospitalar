package br.com.hospital.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.hospital.dto.SalaCirurgicaRequest;
import br.com.hospital.exception.NaoEncontradoException;
import br.com.hospital.exception.RegraNegocioException;
import br.com.hospital.model.ProcedimentoCirurgico;
import br.com.hospital.model.SalaCirurgica;
import br.com.hospital.repository.Repositorio;

@Service
@Transactional
public class SalaCirurgicaService {

    private final Repositorio<SalaCirurgica> repository;
    private final Repositorio<ProcedimentoCirurgico> cirurgiaRepository;
    private final AgendaService agendaService;

    public SalaCirurgicaService(Repositorio<SalaCirurgica> repository, Repositorio<ProcedimentoCirurgico> cirurgiaRepository,
                                AgendaService agendaService) {
        this.repository = repository;
        this.cirurgiaRepository = cirurgiaRepository;
        this.agendaService = agendaService;
    }

    public List<SalaCirurgica> listar() {
        return repository.listar();
    }

    /** Salas sem procedimento no periodo que comeca em data/hora e dura duracaoMinutos. */
    public List<SalaCirurgica> listarDisponiveis(LocalDate data, LocalTime hora, int duracaoMinutos) {
        if (duracaoMinutos <= 0) {
            throw new RegraNegocioException("A duração deve ser maior que zero.");
        }
        LocalDateTime inicio = LocalDateTime.of(data, hora);
        LocalDateTime fim = inicio.plusMinutes(duracaoMinutos);
        return repository.listar().stream()
                .filter(sala -> agendaService.salaLivre(sala.getId(), inicio, fim))
                .toList();
    }

    public SalaCirurgica buscar(Long id) {
        return repository.buscarPorId(id)
                .orElseThrow(() -> new NaoEncontradoException("Sala cirúrgica " + id + " não encontrada."));
    }

    public SalaCirurgica cadastrar(SalaCirurgicaRequest dados) {
        validarNumeroUnico(dados.numero(), null);
        return repository.salvar(new SalaCirurgica(dados.numero(), dados.descricao()));
    }

    public SalaCirurgica atualizar(Long id, SalaCirurgicaRequest dados) {
        SalaCirurgica sala = buscar(id);
        validarNumeroUnico(dados.numero(), id);
        sala.atualizar(dados.numero(), dados.descricao());
        return repository.salvar(sala);
    }

    /** So remove salas sem procedimentos pendentes e que nao aparecem no historico de procedimentos. */
    public void remover(Long id) {
        SalaCirurgica sala = buscar(id);
        List<ProcedimentoCirurgico> daSala = cirurgiaRepository.listar().stream()
                .filter(p -> p.getSala().getId().equals(id))
                .toList();
        if (daSala.stream().anyMatch(ProcedimentoCirurgico::estaPendente)) {
            throw new RegraNegocioException("A sala cirúrgica " + sala.getNumero()
                    + " possui procedimentos agendados ou em andamento.");
        }
        if (!daSala.isEmpty()) {
            throw new RegraNegocioException("A sala cirúrgica " + sala.getNumero()
                    + " consta no histórico de procedimentos e não pode ser removida.");
        }
        repository.remover(id);
    }

    private void validarNumeroUnico(String numero, Long idIgnorado) {
        boolean repetido = repository.listar().stream()
                .filter(s -> !s.getId().equals(idIgnorado))
                .anyMatch(s -> s.getNumero().equalsIgnoreCase(numero));
        if (repetido) {
            throw new RegraNegocioException("Já existe uma sala cirúrgica com o número " + numero + ".");
        }
    }
}
