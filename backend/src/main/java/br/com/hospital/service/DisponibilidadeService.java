package br.com.hospital.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.hospital.enums.CategoriaProfissional;
import br.com.hospital.enums.Especialidade;
import br.com.hospital.exception.RegraNegocioException;
import br.com.hospital.model.Consulta;
import br.com.hospital.model.MedicoEspecialista;
import br.com.hospital.model.Profissional;

/**
 * Responde quais profissionais estao livres em um dia e horario,
 * filtrando por area de atuacao (especialidade) ou categoria.
 * Considera livre quem consegue receber uma consulta (30 minutos) a partir do horario.
 */
@Service
@Transactional
public class DisponibilidadeService {

    private final ProfissionalService profissionalService;
    private final AgendaService agendaService;

    public DisponibilidadeService(ProfissionalService profissionalService, AgendaService agendaService) {
        this.profissionalService = profissionalService;
        this.agendaService = agendaService;
    }

    public List<Profissional> listarDisponiveis(Especialidade especialidade, CategoriaProfissional categoria,
                                                LocalDate data, LocalTime hora) {
        if ((data == null) != (hora == null)) {
            throw new RegraNegocioException("Informe data e hora juntas para consultar a disponibilidade.");
        }
        return profissionalService.listar().stream()
                .filter(p -> categoria == null || p.getCategoria().equals(categoria.name()))
                .filter(p -> especialidade == null
                        || (p instanceof MedicoEspecialista m && m.getEspecialidade() == especialidade))
                .filter(p -> data == null || estaLivre(p, data, hora))
                .toList();
    }

    public boolean estaLivre(Profissional profissional, LocalDate data, LocalTime hora) {
        LocalDateTime inicio = LocalDateTime.of(data, hora);
        return agendaService.profissionalLivre(profissional.getId(), inicio, inicio.plus(Consulta.DURACAO));
    }
}
