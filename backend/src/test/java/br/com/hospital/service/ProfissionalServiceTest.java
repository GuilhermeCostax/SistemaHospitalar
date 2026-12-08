package br.com.hospital.service;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import java.time.LocalTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import br.com.hospital.enums.Especialidade;
import br.com.hospital.exception.ProfissionalIncompativelException;
import br.com.hospital.model.Cirurgiao;
import br.com.hospital.model.ClinicoGeral;
import br.com.hospital.model.Consulta;
import br.com.hospital.model.ConsultaRotina;
import br.com.hospital.model.MedicoEspecialista;
import br.com.hospital.model.Paciente;
import br.com.hospital.model.ProcedimentoCirurgico;
import br.com.hospital.model.Profissional;
import br.com.hospital.repository.RepositorioMemoria;

/** Compatibilidade do profissional com o procedimento cirurgico e disponibilidade na agenda. */
class ProfissionalServiceTest {

    private static final LocalDate DIA = LocalDate.now().plusDays(5);

    private RepositorioMemoria<Profissional> profissionais;
    private RepositorioMemoria<Consulta> consultas;
    private ProfissionalService service;
    private DisponibilidadeService disponibilidade;

    private ClinicoGeral clinico;
    private MedicoEspecialista cardiologista;
    private Cirurgiao cirurgiao;

    @BeforeEach
    void setUp() {
        profissionais = new RepositorioMemoria<>();
        consultas = new RepositorioMemoria<>();
        RepositorioMemoria<ProcedimentoCirurgico> cirurgias = new RepositorioMemoria<>();
        service = new ProfissionalService(profissionais, consultas, new RepositorioMemoria<>(),
                new RepositorioMemoria<>());
        disponibilidade = new DisponibilidadeService(service, new AgendaService(consultas, cirurgias));

        clinico = new ClinicoGeral("Dr. Rafael", "CRM-1", null, null);
        cardiologista = new MedicoEspecialista("Dra. Helena", "CRM-2", null, null, Especialidade.CARDIOLOGIA);
        cirurgiao = new Cirurgiao("Dr. Paulo", "CRM-3", null, null, "Cirurgia geral");
        profissionais.salvar(clinico);
        profissionais.salvar(cardiologista);
        profissionais.salvar(cirurgiao);
    }

    @Test
    void cirurgiaoEstaHabilitadoParaProcedimentos() {
        assertSame(cirurgiao, service.buscarCirurgiao(cirurgiao.getId()));
    }

    @Test
    void profissionalQueNaoECirurgiaoNaoPodeRealizarProcedimento() {
        ProfissionalIncompativelException erro = assertThrows(ProfissionalIncompativelException.class,
                () -> service.buscarCirurgiao(clinico.getId()));
        assertTrue(erro.getMessage().contains("Dr. Rafael"));
        assertThrows(ProfissionalIncompativelException.class, () -> service.buscarCirurgiao(cardiologista.getId()));
    }

    @Test
    void profissionalComConsultaNoHorarioNaoApareceComoDisponivel() {
        Paciente ana = new Paciente("Ana", "111", LocalDate.of(1990, 1, 1), null, null, null);
        ana.setId(1L);
        consultas.salvar(new ConsultaRotina(ana, clinico, DIA, LocalTime.of(9, 0), "Avaliação"));

        assertFalse(disponibilidade.estaLivre(clinico, DIA, LocalTime.of(9, 0)));
        assertFalse(disponibilidade.estaLivre(clinico, DIA, LocalTime.of(9, 15)));
        assertTrue(disponibilidade.estaLivre(clinico, DIA, LocalTime.of(9, 30)));
        assertTrue(disponibilidade.estaLivre(cardiologista, DIA, LocalTime.of(9, 0)));
        // as 09:00 so a cardiologista e o cirurgiao estao livres
        assertEquals(2, disponibilidade.listarDisponiveis(null, null, DIA, LocalTime.of(9, 0)).size());
    }
}
