package br.com.hospital.service;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import java.time.LocalTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import br.com.hospital.enums.SituacaoConsulta;
import br.com.hospital.enums.TipoCirurgia;
import br.com.hospital.exception.AtendimentoIndisponivelException;
import br.com.hospital.model.Cirurgiao;
import br.com.hospital.model.ClinicoGeral;
import br.com.hospital.model.Consulta;
import br.com.hospital.model.ConsultaRotina;
import br.com.hospital.model.Entidade;
import br.com.hospital.model.Paciente;
import br.com.hospital.model.ProcedimentoCirurgico;
import br.com.hospital.model.SalaCirurgica;
import br.com.hospital.repository.RepositorioMemoria;

/** Regras de disponibilidade: profissional, paciente e sala cirurgica nao podem ter periodos sobrepostos. */
class AgendaServiceTest {

    private static final LocalDate DIA = LocalDate.now().plusDays(10);

    private RepositorioMemoria<Consulta> consultas;
    private RepositorioMemoria<ProcedimentoCirurgico> cirurgias;
    private AgendaService agenda;

    private long proximoId = 1;
    private Paciente ana;
    private Paciente beto;
    private ClinicoGeral rafael;
    private Cirurgiao paulo;
    private Cirurgiao marta;
    private SalaCirurgica sala1;

    @BeforeEach
    void setUp() {
        consultas = new RepositorioMemoria<>();
        cirurgias = new RepositorioMemoria<>();
        agenda = new AgendaService(consultas, cirurgias);

        ana = comId(new Paciente("Ana", "111", LocalDate.of(1990, 1, 1), null, null, null));
        beto = comId(new Paciente("Beto", "222", LocalDate.of(1980, 1, 1), null, null, null));
        rafael = comId(new ClinicoGeral("Dr. Rafael", "CRM-1", null, null));
        paulo = comId(new Cirurgiao("Dr. Paulo", "CRM-2", null, null, "Geral"));
        marta = comId(new Cirurgiao("Dra. Marta", "CRM-3", null, null, "Geral"));
        sala1 = comId(new SalaCirurgica("S1", null));
    }

    private <T extends Entidade> T comId(T entidade) {
        entidade.setId(proximoId++);
        return entidade;
    }

    private Consulta consulta(Paciente paciente, String hora) {
        return new ConsultaRotina(paciente, rafael, DIA, LocalTime.parse(hora), "Avaliação");
    }

    private ProcedimentoCirurgico cirurgia(Paciente paciente, Cirurgiao cirurgiao, SalaCirurgica sala,
                                           String hora, int duracao) {
        return new ProcedimentoCirurgico(paciente, cirurgiao, sala, DIA, LocalTime.parse(hora), duracao,
                "Apendicectomia", TipoCirurgia.ELETIVA, null);
    }

    private Consulta agendada(Consulta consulta) {
        agenda.validarAgendamento(consulta);
        return consultas.salvar(consulta);
    }

    private ProcedimentoCirurgico agendada(ProcedimentoCirurgico procedimento) {
        agenda.validarAgendamento(procedimento);
        return cirurgias.salvar(procedimento);
    }

    // ---------- profissional

    @Test
    void profissionalNaoTemDoisAtendimentosNoMesmoHorario() {
        agendada(consulta(ana, "09:00"));
        AtendimentoIndisponivelException erro = assertThrows(AtendimentoIndisponivelException.class,
                () -> agenda.validarAgendamento(consulta(beto, "09:00")));
        assertTrue(erro.getMessage().contains("Dr. Rafael"));
    }

    @Test
    void conflitoConsideraOPeriodoENaoSoOHorarioExato() {
        agendada(consulta(ana, "09:00"));
        // 09:15 cai dentro da consulta das 09:00 (30 minutos)
        assertThrows(AtendimentoIndisponivelException.class, () -> agenda.validarAgendamento(consulta(beto, "09:15")));
        // 09:30 comeca exatamente quando a anterior termina
        assertDoesNotThrow(() -> agenda.validarAgendamento(consulta(beto, "09:30")));
    }

    @Test
    void cirurgiaoNaoOperaEmDuasSalasAoMesmoTempo() {
        SalaCirurgica sala2 = comId(new SalaCirurgica("S2", null));
        agendada(cirurgia(ana, paulo, sala1, "08:00", 120));
        assertThrows(AtendimentoIndisponivelException.class,
                () -> agenda.validarAgendamento(cirurgia(beto, paulo, sala2, "09:00", 60)));
    }

    // ---------- paciente

    @Test
    void pacienteNaoTemDoisAtendimentosSimultaneos() {
        ClinicoGeral outroClinico = comId(new ClinicoGeral("Dra. Lia", "CRM-9", null, null));
        agendada(consulta(ana, "09:00"));

        Consulta comOutroMedico = new ConsultaRotina(ana, outroClinico, DIA, LocalTime.of(9, 0), "Retorno");
        AtendimentoIndisponivelException erro = assertThrows(AtendimentoIndisponivelException.class,
                () -> agenda.validarAgendamento(comOutroMedico));
        assertTrue(erro.getMessage().contains("paciente Ana"));
    }

    @Test
    void pacienteEmCirurgiaNaoPodeTerConsultaNoMesmoPeriodo() {
        agendada(cirurgia(ana, paulo, sala1, "08:00", 120));
        assertThrows(AtendimentoIndisponivelException.class, () -> agenda.validarAgendamento(consulta(ana, "09:30")));
        assertDoesNotThrow(() -> agenda.validarAgendamento(consulta(ana, "10:00")));
    }

    // ---------- sala cirurgica

    @Test
    void salaReservadaNaoRecebeOutroProcedimentoNoMesmoPeriodo() {
        agendada(cirurgia(ana, paulo, sala1, "08:00", 120));
        // outro cirurgiao e outro paciente, mas a mesma sala
        AtendimentoIndisponivelException erro = assertThrows(AtendimentoIndisponivelException.class,
                () -> agenda.validarAgendamento(cirurgia(beto, marta, sala1, "09:00", 60)));
        assertTrue(erro.getMessage().contains("sala cirúrgica S1"));

        assertDoesNotThrow(() -> agenda.validarAgendamento(cirurgia(beto, marta, sala1, "10:00", 60)));
    }

    @Test
    void salaLiberadaQuandoOProcedimentoECancelado() {
        ProcedimentoCirurgico primeiro = agendada(cirurgia(ana, paulo, sala1, "08:00", 120));
        assertFalse(agenda.salaLivre(sala1.getId(), DIA.atTime(9, 0), DIA.atTime(10, 0)));

        primeiro.cancelar();
        assertTrue(agenda.salaLivre(sala1.getId(), DIA.atTime(9, 0), DIA.atTime(10, 0)));
        assertDoesNotThrow(() -> agenda.validarAgendamento(cirurgia(beto, marta, sala1, "09:00", 60)));
    }

    // ---------- atendimentos que nao ocupam mais a agenda

    @Test
    void consultaCanceladaOuConcluidaLiberaOHorario() {
        Consulta cancelada = agendada(consulta(ana, "09:00"));
        cancelada.mudarSituacao(SituacaoConsulta.CANCELADA);
        assertDoesNotThrow(() -> agenda.validarAgendamento(consulta(beto, "09:00")));
        assertTrue(agenda.profissionalLivre(rafael.getId(), DIA.atTime(9, 0), DIA.atTime(9, 30)));
    }

    @Test
    void atendimentoIgnoradoNaoContaComoConflito() {
        Consulta original = agendada(consulta(ana, "09:00"));
        // remarcar para 09:15 cruzaria com a propria consulta original, que sera cancelada
        Consulta remarcada = consulta(ana, "09:15");
        assertThrows(AtendimentoIndisponivelException.class, () -> agenda.validarAgendamento(remarcada));
        assertDoesNotThrow(() -> agenda.validarAgendamento(remarcada, original));
    }

    // ---------- interface funcional

    @Test
    void regrasPodemSerCombinadasComoLambdas() {
        Consulta a = consulta(ana, "09:00");
        Consulta b = consulta(ana, "09:00");
        Consulta c = consulta(beto, "09:00");

        assertTrue(RegraConflito.mesmoPaciente().verificar(a, b).isPresent());
        assertTrue(RegraConflito.mesmoPaciente().verificar(a, c).isEmpty());
        assertTrue(RegraConflito.mesmaSalaCirurgica().verificar(a, b).isEmpty());

        RegraConflito nuncaConflita = (novo, existente) -> java.util.Optional.empty();
        assertTrue(nuncaConflita.verificar(a, b).isEmpty());
    }
}
