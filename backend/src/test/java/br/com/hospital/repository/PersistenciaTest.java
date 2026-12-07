package br.com.hospital.repository;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import br.com.hospital.dto.ConsultaRequest;
import br.com.hospital.dto.InternacaoRequest;
import br.com.hospital.dto.PacienteRequest;
import br.com.hospital.dto.ProfissionalRequest;
import br.com.hospital.dto.QuartoRequest;
import br.com.hospital.enums.CategoriaProfissional;
import br.com.hospital.enums.Especialidade;
import br.com.hospital.enums.StatusInternacao;
import br.com.hospital.enums.TipoConsulta;
import br.com.hospital.enums.TipoQuarto;
import br.com.hospital.model.Consulta;
import br.com.hospital.model.ConsultaEspecializada;
import br.com.hospital.model.Internacao;
import br.com.hospital.model.MedicoEspecialista;
import br.com.hospital.model.PassagemQuarto;
import br.com.hospital.service.ConsultaService;
import br.com.hospital.service.InternacaoService;
import br.com.hospital.service.PacienteService;
import br.com.hospital.service.ProfissionalService;
import br.com.hospital.service.QuartoService;
import jakarta.persistence.EntityManager;

/**
 * Confere o mapeamento JPA: grava pelos services, limpa o contexto de persistencia
 * (obrigando a ler do banco de novo) e verifica relacionamentos, heranca e historico.
 */
@SpringBootTest
@Transactional
class PersistenciaTest {

    @Autowired
    private EntityManager em;
    @Autowired
    private PacienteService pacientes;
    @Autowired
    private ProfissionalService profissionais;
    @Autowired
    private QuartoService quartos;
    @Autowired
    private ConsultaService consultas;
    @Autowired
    private InternacaoService internacoes;

    private void recarregarDoBanco() {
        em.flush();
        em.clear();
    }

    @Test
    void consultaEspecializadaVoltaDoBancoComOTipoEOsRelacionamentos() {
        Long ana = pacientes.cadastrar(new PacienteRequest("Ana", "111.111.111-11", LocalDate.of(1990, 1, 1),
                null, null, null)).getId();
        Long helena = profissionais.cadastrar(new ProfissionalRequest("Dra. Helena", "CRM-1", null, null,
                CategoriaProfissional.ESPECIALISTA, Especialidade.CARDIOLOGIA, null)).getId();
        LocalDate dia = LocalDate.now().plusDays(3);
        Long id = consultas.agendar(new ConsultaRequest(TipoConsulta.ESPECIALIZADA, ana, helena, dia,
                LocalTime.of(9, 0), "Retorno", Especialidade.CARDIOLOGIA)).getId();

        recarregarDoBanco();

        Consulta lida = consultas.buscar(id);
        ConsultaEspecializada especializada = assertInstanceOf(ConsultaEspecializada.class, lida);
        assertEquals(Especialidade.CARDIOLOGIA, especializada.getEspecialidade());
        assertEquals("Ana", lida.getPaciente().getNome());
        assertInstanceOf(MedicoEspecialista.class, lida.getMedico());
        assertEquals(dia, lida.getData());
        assertEquals(LocalTime.of(9, 0), lida.getHora());
    }

    @Test
    void historicoDeQuartosEOcupacaoSaoGravados() {
        Long ana = pacientes.cadastrar(new PacienteRequest("Ana", "222.222.222-22", LocalDate.of(1990, 1, 1),
                null, null, null)).getId();
        Long medico = profissionais.cadastrar(new ProfissionalRequest("Dr. Rafael", "CRM-2", null, null,
                CategoriaProfissional.CLINICO_GERAL, null, null)).getId();
        Long q101 = quartos.cadastrar(new QuartoRequest("101", "1º andar", TipoQuarto.ENFERMARIA, 2)).getId();
        Long q301 = quartos.cadastrar(new QuartoRequest("301", "3º andar", TipoQuarto.UTI, 1)).getId();
        LocalDate entrada = LocalDate.now().minusDays(5);
        Long id = internacoes.internar(new InternacaoRequest(ana, medico, q101, entrada, null, null)).getId();
        internacoes.trocarQuarto(id, q301, entrada.plusDays(2));
        internacoes.darAlta(id, entrada.plusDays(4));

        recarregarDoBanco();

        Internacao lida = internacoes.buscar(id);
        assertEquals(StatusInternacao.ALTA_REALIZADA, lida.getStatus());
        List<PassagemQuarto> historico = lida.getHistoricoQuartos();
        assertEquals(2, historico.size());
        assertEquals("101", historico.get(0).getQuarto().getNumero());
        assertEquals(entrada, historico.get(0).getDataEntrada());
        assertEquals(entrada.plusDays(2), historico.get(0).getDataSaida());
        assertEquals("301", historico.get(1).getQuarto().getNumero());
        assertEquals(entrada.plusDays(4), historico.get(1).getDataSaida());
        // as vagas liberadas pela troca e pela alta foram gravadas
        assertEquals(0, quartos.buscar(q101).getOcupacao());
        assertEquals(0, quartos.buscar(q301).getOcupacao());
        assertEquals(1, internacoes.listar(null, null, q101).size(), "consulta pelo quarto usa o historico");
    }
}
