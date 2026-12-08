package br.com.hospital;

import java.time.LocalDate;
import java.time.LocalTime;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import br.com.hospital.dto.CirurgiaRequest;
import br.com.hospital.dto.ConsultaRequest;
import br.com.hospital.dto.EmergenciaRequest;
import br.com.hospital.dto.InternacaoRequest;
import br.com.hospital.dto.PacienteRequest;
import br.com.hospital.dto.ProfissionalRequest;
import br.com.hospital.dto.QuartoRequest;
import br.com.hospital.dto.SalaCirurgicaRequest;
import br.com.hospital.enums.CategoriaProfissional;
import br.com.hospital.enums.Especialidade;
import br.com.hospital.enums.PrioridadeEmergencia;
import br.com.hospital.enums.SituacaoConsulta;
import br.com.hospital.enums.TipoCirurgia;
import br.com.hospital.enums.TipoConsulta;
import br.com.hospital.enums.TipoQuarto;
import br.com.hospital.service.CirurgiaService;
import br.com.hospital.service.ConsultaService;
import br.com.hospital.service.EmergenciaService;
import br.com.hospital.service.InternacaoService;
import br.com.hospital.service.PacienteService;
import br.com.hospital.service.ProfissionalService;
import br.com.hospital.service.QuartoService;
import br.com.hospital.service.SalaCirurgicaService;

/**
 * Dados de exemplo gravados na primeira execucao, quando o banco ainda esta vazio.
 * Tudo passa pelos services, entao as mesmas regras de negocio da API sao aplicadas.
 * Desligue com hospital.carga-inicial=false (os testes ja fazem isso).
 */
@Component
@ConditionalOnProperty(name = "hospital.carga-inicial", havingValue = "true")
public class CargaInicial implements CommandLineRunner {

    private static final Logger LOG = LoggerFactory.getLogger(CargaInicial.class);

    private final PacienteService pacientes;
    private final ProfissionalService profissionais;
    private final QuartoService quartos;
    private final SalaCirurgicaService salas;
    private final ConsultaService consultas;
    private final InternacaoService internacoes;
    private final CirurgiaService cirurgias;
    private final EmergenciaService emergencias;

    public CargaInicial(PacienteService pacientes, ProfissionalService profissionais, QuartoService quartos,
                        SalaCirurgicaService salas, ConsultaService consultas, InternacaoService internacoes,
                        CirurgiaService cirurgias, EmergenciaService emergencias) {
        this.pacientes = pacientes;
        this.profissionais = profissionais;
        this.quartos = quartos;
        this.salas = salas;
        this.consultas = consultas;
        this.internacoes = internacoes;
        this.cirurgias = cirurgias;
        this.emergencias = emergencias;
    }

    @Override
    @Transactional // tudo ou nada: uma falha no meio nao deixa o banco meio preenchido
    public void run(String... args) {
        if (!pacientes.listar().isEmpty() || !profissionais.listar().isEmpty()) {
            return;
        }
        LOG.info("Banco vazio: gravando dados de exemplo.");

        Long mariana = paciente("Mariana Oliveira", "123.456.789-10", LocalDate.of(1988, 4, 12),
                "(31) 98877-1020", "mariana.oliveira@email.com", "Rua das Acácias, 120 - Belo Horizonte");
        Long carlos = paciente("Carlos Henrique Santos", "987.654.321-00", LocalDate.of(1975, 9, 3),
                "(31) 99714-3344", "carlos.santos@email.com", "Av. Afonso Pena, 1500 - Belo Horizonte");
        Long ana = paciente("Ana Clara Ribeiro", "456.789.123-55", LocalDate.of(1996, 1, 27),
                "(31) 98521-7788", "ana.ribeiro@email.com", "Rua Ouro Preto, 45 - Contagem");
        Long pedro = paciente("Pedro Lucas Almeida", "321.654.987-77", LocalDate.of(2012, 7, 18),
                "(31) 99102-5566", "pedro.almeida@email.com", "Rua Itapemirim, 300 - Betim");
        Long beatriz = paciente("Beatriz Costa Lima", "741.852.963-11", LocalDate.of(1959, 11, 8),
                "(31) 98234-9911", "beatriz.lima@email.com", "Rua Platina, 88 - Belo Horizonte");

        Long helena = profissional("Dra. Helena Martins", "CRM-MG 45821", CategoriaProfissional.ESPECIALISTA,
                Especialidade.CARDIOLOGIA, null);
        Long rafael = profissional("Dr. Rafael Mendes", "CRM-MG 38104", CategoriaProfissional.CLINICO_GERAL,
                null, null);
        Long juliana = profissional("Dra. Juliana Ferreira", "CRM-MG 52310", CategoriaProfissional.ESPECIALISTA,
                Especialidade.ORTOPEDIA, null);
        Long paulo = profissional("Dr. Paulo Viana", "CRM-MG 29977", CategoriaProfissional.CIRURGIAO,
                null, "Cirurgia geral");

        Long q201 = quarto("201", "2º andar", TipoQuarto.ENFERMARIA, 4);
        Long q202 = quarto("202", "2º andar", TipoQuarto.ENFERMARIA, 2);
        quarto("203", "2º andar", TipoQuarto.APARTAMENTO, 1);
        Long q301 = quarto("301", "3º andar", TipoQuarto.UTI, 1);
        quarto("302", "3º andar", TipoQuarto.UTI, 1);
        quarto("303", "3º andar", TipoQuarto.APARTAMENTO, 1);

        Long sala1 = salas.cadastrar(new SalaCirurgicaRequest("CC-01", "Centro cirúrgico - sala 1")).getId();
        salas.cadastrar(new SalaCirurgicaRequest("CC-02", "Centro cirúrgico - sala 2"));

        LocalDate amanha = LocalDate.now().plusDays(1);
        LocalDate depois = LocalDate.now().plusDays(2);
        Long consultaMariana = consultas.agendar(new ConsultaRequest(TipoConsulta.ESPECIALIZADA, mariana, helena,
                amanha, LocalTime.of(9, 0), "Acompanhamento cardiológico", Especialidade.CARDIOLOGIA)).getId();
        consultas.mudarSituacao(consultaMariana, SituacaoConsulta.CONFIRMADA);
        consultas.agendar(new ConsultaRequest(TipoConsulta.ROTINA, ana, rafael,
                amanha, LocalTime.of(10, 30), "Check-up anual", null));
        consultas.agendar(new ConsultaRequest(TipoConsulta.ESPECIALIZADA, pedro, juliana,
                depois, LocalTime.of(14, 0), "Dor no joelho após queda", Especialidade.ORTOPEDIA));

        internacoes.internar(new InternacaoRequest(carlos, rafael, q201, LocalDate.now().minusDays(2),
                LocalDate.now().plusDays(3), "Observação pós-crise hipertensiva."));
        internacoes.internar(new InternacaoRequest(beatriz, helena, q301, LocalDate.now().minusDays(1),
                LocalDate.now().plusDays(5), "Monitoramento cardíaco contínuo."));
        Long internacaoAna = internacoes.internar(new InternacaoRequest(ana, rafael, q202,
                LocalDate.now().minusDays(10), null, "Pneumonia tratada com antibiótico.")).getId();
        internacoes.darAlta(internacaoAna, LocalDate.now().minusDays(4));

        cirurgias.agendar(new CirurgiaRequest(mariana, paulo, sala1, depois, LocalTime.of(8, 0), 120,
                "Colecistectomia por videolaparoscopia", TipoCirurgia.ELETIVA, "Jejum de 8 horas."));

        emergencias.registrar(new EmergenciaRequest(pedro, PrioridadeEmergencia.MODERADA,
                "Febre alta e dor de garganta"));
    }

    private Long paciente(String nome, String cpf, LocalDate nascimento, String telefone, String email,
                          String endereco) {
        return pacientes.cadastrar(new PacienteRequest(nome, cpf, nascimento, telefone, email, endereco)).getId();
    }

    private Long profissional(String nome, String registro, CategoriaProfissional categoria,
                              Especialidade especialidade, String area) {
        return profissionais.cadastrar(new ProfissionalRequest(nome, registro, null, null, categoria,
                especialidade, area)).getId();
    }

    private Long quarto(String numero, String andar, TipoQuarto tipo, int capacidade) {
        return quartos.cadastrar(new QuartoRequest(numero, andar, tipo, capacidade)).getId();
    }
}
