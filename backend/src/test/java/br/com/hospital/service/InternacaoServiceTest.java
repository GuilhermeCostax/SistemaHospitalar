package br.com.hospital.service;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import br.com.hospital.model.Profissional;
import br.com.hospital.model.Consulta;
import br.com.hospital.model.AtendimentoEmergencia;
import br.com.hospital.model.ProcedimentoCirurgico;
import br.com.hospital.repository.RepositorioMemoria;
import br.com.hospital.dto.InternacaoRequest;
import br.com.hospital.enums.StatusInternacao;
import br.com.hospital.enums.TipoQuarto;
import br.com.hospital.exception.InternacaoSimultaneaException;
import br.com.hospital.exception.QuartoSemVagasException;
import br.com.hospital.exception.RegraNegocioException;
import br.com.hospital.model.ClinicoGeral;
import br.com.hospital.model.Internacao;
import br.com.hospital.model.Paciente;
import br.com.hospital.model.Quarto;

/**
 * Regras de internacao testadas no service, sem subir o Spring: vagas, capacidade
 * maxima, alta liberando o quarto e paciente sem duas internacoes ao mesmo tempo.
 */
class InternacaoServiceTest {

    private RepositorioMemoria<Internacao> internacoes;
    private RepositorioMemoria<Paciente> pacientes;
    private RepositorioMemoria<Quarto> quartos;
    private InternacaoService service;

    private Long medicoId;
    private Quarto uti;
    private Quarto enfermaria;

    @BeforeEach
    void setUp() {
        RepositorioMemoria<Consulta> consultas = new RepositorioMemoria<>();
        RepositorioMemoria<ProcedimentoCirurgico> cirurgias = new RepositorioMemoria<>();
        RepositorioMemoria<AtendimentoEmergencia> emergencias = new RepositorioMemoria<>();
        RepositorioMemoria<Profissional> profissionais = new RepositorioMemoria<>();
        internacoes = new RepositorioMemoria<>();
        pacientes = new RepositorioMemoria<>();
        quartos = new RepositorioMemoria<>();

        service = new InternacaoService(internacoes,
                new PacienteService(pacientes, consultas, internacoes, cirurgias, emergencias),
                new ProfissionalService(profissionais, consultas, internacoes, emergencias),
                new QuartoService(quartos, internacoes));

        medicoId = profissionais.salvar(new ClinicoGeral("Dr. Rafael", "CRM-1", null, null)).getId();
        uti = quartos.salvar(new Quarto("301", "3º andar", TipoQuarto.UTI, 1));
        enfermaria = quartos.salvar(new Quarto("101", "1º andar", TipoQuarto.ENFERMARIA, 2));
    }

    private Long novoPaciente(String nome) {
        return pacientes.salvar(new Paciente(nome, nome + "-cpf", LocalDate.of(1990, 1, 1), null, null, null)).getId();
    }

    private Internacao internar(Long pacienteId, Quarto quarto) {
        return service.internar(new InternacaoRequest(pacienteId, medicoId, quarto.getId(), null, null, null));
    }

    // ---------- disponibilidade de vagas

    @Test
    void internaQuandoOQuartoTemVaga() {
        Internacao internacao = internar(novoPaciente("Ana"), uti);

        assertEquals(StatusInternacao.EM_ANDAMENTO, internacao.getStatus());
        assertSame(uti, internacao.getQuarto());
        assertEquals(1, uti.getOcupacao());
        assertFalse(uti.temVaga());
    }

    @Test
    void quartoSemVagasLancaQuartoSemVagasException() {
        internar(novoPaciente("Ana"), uti);
        Long beto = novoPaciente("Beto");

        QuartoSemVagasException erro = assertThrows(QuartoSemVagasException.class, () -> internar(beto, uti));
        assertTrue(erro.getMessage().contains("301"));
        // nada foi registrado para o paciente recusado
        assertEquals(1, internacoes.listar().size());
        assertEquals(1, uti.getOcupacao());
    }

    // ---------- capacidade maxima

    @Test
    void ocupacaoNuncaPassaDaCapacidadeDoQuarto() {
        internar(novoPaciente("Ana"), enfermaria);
        internar(novoPaciente("Beto"), enfermaria);
        Long caio = novoPaciente("Caio");

        assertThrows(QuartoSemVagasException.class, () -> internar(caio, enfermaria));
        assertEquals(enfermaria.getCapacidade(), enfermaria.getOcupacao());
        assertEquals(0, enfermaria.getVagasDisponiveis());
    }

    @Test
    void capacidadeNaoPodeSerReduzidaAbaixoDaOcupacao() {
        internar(novoPaciente("Ana"), enfermaria);
        internar(novoPaciente("Beto"), enfermaria);
        assertThrows(RegraNegocioException.class,
                () -> enfermaria.atualizar("101", "1º andar", TipoQuarto.ENFERMARIA, 1));
        assertEquals(2, enfermaria.getCapacidade());
    }

    // ---------- alta

    @Test
    void altaRegistraADataELiberaAVaga() {
        Internacao internacao = internar(novoPaciente("Ana"), uti);
        LocalDate dataAlta = LocalDate.now().plusDays(3);

        service.darAlta(internacao.getId(), dataAlta);

        assertEquals(StatusInternacao.ALTA_REALIZADA, internacao.getStatus());
        assertEquals(dataAlta, internacao.getDataAlta());
        assertTrue(uti.temVaga());
        // a vaga liberada pode ser usada por outro paciente
        assertDoesNotThrow(() -> internar(novoPaciente("Beto"), uti));
    }

    @Test
    void altaNaoPodeSerRegistradaDuasVezes() {
        Internacao internacao = internar(novoPaciente("Ana"), enfermaria);
        service.darAlta(internacao.getId(), null);
        assertThrows(RegraNegocioException.class, () -> service.darAlta(internacao.getId(), null));
        assertEquals(0, enfermaria.getOcupacao());
    }

    // ---------- internacoes simultaneas

    @Test
    void pacienteNaoPodeTerDuasInternacoesAoMesmoTempo() {
        Long ana = novoPaciente("Ana");
        internar(ana, enfermaria);

        InternacaoSimultaneaException erro = assertThrows(InternacaoSimultaneaException.class,
                () -> internar(ana, uti));
        assertTrue(erro.getMessage().contains("Ana"));
        assertTrue(uti.temVaga(), "o quarto da tentativa recusada nao pode ficar ocupado");
        assertEquals(1, internacoes.listar().size());
    }

    @Test
    void depoisDaAltaOPacientePodeSerInternadoDeNovo() {
        Long ana = novoPaciente("Ana");
        Internacao primeira = internar(ana, enfermaria);
        service.darAlta(primeira.getId(), null);

        Internacao segunda = internar(ana, uti);
        assertEquals(StatusInternacao.EM_ANDAMENTO, segunda.getStatus());
        assertEquals(2, service.listar(null, ana, null).size());
    }
}
