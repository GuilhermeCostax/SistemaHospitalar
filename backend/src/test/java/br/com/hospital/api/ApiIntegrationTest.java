package br.com.hospital.api;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * Testa as rotas da API de ponta a ponta. Os repositorios ficam em memoria,
 * entao o contexto e recriado a cada teste para comecar sempre do zero.
 * Ids criados no setUp: paciente 1, clinico 1, cardiologista 2, cirurgiao 3.
 */
@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class ApiIntegrationTest {

    private static final String DATA = LocalDate.now().plusDays(10).toString();

    @Autowired
    private MockMvc mvc;

    @BeforeEach
    void setUp() throws Exception {
        enviar(post("/pacientes"), """
                {"nome": "Ana", "cpf": "111", "dataNascimento": "1990-01-01"}""").andExpect(status().isCreated());
        enviar(post("/profissionais"), """
                {"nome": "Rafael", "registro": "CRM-1", "categoria": "CLINICO_GERAL"}""").andExpect(status().isCreated());
        enviar(post("/profissionais"), """
                {"nome": "Helena", "registro": "CRM-2", "categoria": "ESPECIALISTA",
                 "especialidade": "CARDIOLOGIA"}""").andExpect(status().isCreated());
        enviar(post("/profissionais"), """
                {"nome": "Paulo", "registro": "CRM-3", "categoria": "CIRURGIAO",
                 "areaCirurgica": "Geral"}""").andExpect(status().isCreated());
    }

    private ResultActions enviar(MockHttpServletRequestBuilder requisicao, String json) throws Exception {
        return mvc.perform(requisicao.contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private ResultActions agendarRotina(String hora) throws Exception {
        return enviar(post("/consultas"), """
                {"tipo": "ROTINA", "pacienteId": 1, "medicoId": 1, "data": "%s", "hora": "%s",
                 "motivo": "Avaliação"}""".formatted(DATA, hora));
    }

    // ---------- profissionais

    @Test
    void cadaCategoriaApareceComSeusDados() throws Exception {
        mvc.perform(get("/profissionais"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[0].categoria").value("CLINICO_GERAL"))
                .andExpect(jsonPath("$[1].especialidade").value("CARDIOLOGIA"))
                .andExpect(jsonPath("$[2].areaCirurgica").value("Geral"));
    }

    @Test
    void especialistaSemEspecialidadeERecusado() throws Exception {
        enviar(post("/profissionais"), """
                {"nome": "X", "registro": "CRM-9", "categoria": "ESPECIALISTA"}""")
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void listaProfissionaisPorAreaEDisponibilidade() throws Exception {
        mvc.perform(get("/profissionais").param("especialidade", "CARDIOLOGIA"))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].nome").value("Helena"));

        agendarRotina("09:00").andExpect(status().isCreated());
        mvc.perform(get("/profissionais/disponiveis").param("categoria", "CLINICO_GERAL")
                        .param("data", DATA).param("hora", "09:00"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
        mvc.perform(get("/profissionais/disponiveis").param("categoria", "CLINICO_GERAL")
                        .param("data", DATA).param("hora", "10:00"))
                .andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void categoriaNaoPodeSerAlteradaNaEdicao() throws Exception {
        enviar(put("/profissionais/1"), """
                {"nome": "Rafael", "registro": "CRM-1", "categoria": "CIRURGIAO", "areaCirurgica": "Geral"}""")
                .andExpect(status().isUnprocessableEntity());
        enviar(put("/profissionais/1"), """
                {"nome": "Rafael Mendes", "registro": "CRM-1", "categoria": "CLINICO_GERAL"}""")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Rafael Mendes"));
    }

    // ---------- consultas

    @Test
    void consultaDeRotinaComEspecialistaERecusada() throws Exception {
        enviar(post("/consultas"), """
                {"tipo": "ROTINA", "pacienteId": 1, "medicoId": 2, "data": "%s", "hora": "09:00",
                 "motivo": "Avaliação"}""".formatted(DATA))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.erro").value("Consulta de rotina deve ser realizada por um clínico geral."));
    }

    @Test
    void consultaEspecializadaExigeAreaCompativel() throws Exception {
        enviar(post("/consultas"), """
                {"tipo": "ESPECIALIZADA", "pacienteId": 1, "medicoId": 2, "data": "%s", "hora": "09:00",
                 "motivo": "Enxaqueca", "especialidade": "NEUROLOGIA"}""".formatted(DATA))
                .andExpect(status().isUnprocessableEntity());
        enviar(post("/consultas"), """
                {"tipo": "ESPECIALIZADA", "pacienteId": 1, "medicoId": 2, "data": "%s", "hora": "09:00",
                 "motivo": "Dor no peito", "especialidade": "CARDIOLOGIA"}""".formatted(DATA))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.modalidade").value("CONSULTA_ESPECIALIZADA"));
    }

    @Test
    void medicoNaoPodeTerDuasConsultasNoMesmoHorario() throws Exception {
        agendarRotina("09:00").andExpect(status().isCreated());
        agendarRotina("09:00").andExpect(status().isUnprocessableEntity());
    }

    @Test
    void situacaoSegueOFluxoEBloqueiaRetrocesso() throws Exception {
        agendarRotina("09:00").andExpect(jsonPath("$.situacao").value("AGENDADA"));

        enviar(put("/consultas/1/situacao"), "{\"situacao\": \"CONCLUIDA\"}")
                .andExpect(status().isUnprocessableEntity());
        for (String s : new String[] {"CONFIRMADA", "EM_ATENDIMENTO", "CONCLUIDA"}) {
            enviar(put("/consultas/1/situacao"), "{\"situacao\": \"" + s + "\"}").andExpect(status().isOk());
        }
        enviar(put("/consultas/1/situacao"), "{\"situacao\": \"AGENDADA\"}")
                .andExpect(status().isUnprocessableEntity());
        mvc.perform(get("/consultas").param("situacao", "CONCLUIDA")).andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void situacaoForaDoEnumERecusada() throws Exception {
        agendarRotina("09:00");
        enviar(put("/consultas/1/situacao"), "{\"situacao\": \"FINALIZADA\"}")
                .andExpect(status().isBadRequest());
    }

    @Test
    void consultaCanceladaERemarcadaComNovoAgendamento() throws Exception {
        agendarRotina("09:00");
        enviar(put("/consultas/1/situacao"), "{\"situacao\": \"CANCELADA\"}").andExpect(status().isOk());

        enviar(post("/consultas/1/remarcar"), """
                {"data": "%s", "hora": "11:00"}""".formatted(DATA))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(2))
                .andExpect(jsonPath("$.situacao").value("AGENDADA"))
                .andExpect(jsonPath("$.consultaOrigemId").value(1));

        mvc.perform(get("/consultas/1"))
                .andExpect(jsonPath("$.situacao").value("CANCELADA"))
                .andExpect(jsonPath("$.remarcadaParaId").value(2));
        enviar(post("/consultas/1/remarcar"), """
                {"data": "%s", "hora": "12:00"}""".formatted(DATA))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void clinicoGeralEncaminhaParaEspecialista() throws Exception {
        agendarRotina("09:00");
        enviar(put("/consultas/1/situacao"), "{\"situacao\": \"CONFIRMADA\"}");
        enviar(put("/consultas/1/situacao"), "{\"situacao\": \"EM_ATENDIMENTO\"}");

        enviar(post("/consultas/1/encaminhamento"), """
                {"especialidade": "CARDIOLOGIA", "medicoId": 2, "data": "%s", "hora": "14:00"}""".formatted(DATA))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.modalidade").value("CONSULTA_ESPECIALIZADA"))
                .andExpect(jsonPath("$.medico.id").value(2));
    }

    // ---------- emergencia e cirurgia

    @Test
    void filaDeEmergenciaOrdenadaPorPrioridade() throws Exception {
        enviar(post("/emergencias"), "{\"pacienteId\": 1, \"prioridade\": \"BAIXA\", \"queixa\": \"Corte\"}");
        enviar(post("/emergencias"), "{\"pacienteId\": 1, \"prioridade\": \"CRITICA\", \"queixa\": \"Parada\"}");
        enviar(put("/emergencias/1/iniciar"), "{\"medicoId\": 1}").andExpect(status().isOk());

        mvc.perform(get("/emergencias").param("status", "AGUARDANDO_AVALIACAO"))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].prioridade").value("CRITICA"));
        mvc.perform(get("/emergencias"))
                .andExpect(jsonPath("$[0].prioridade").value("CRITICA"))
                .andExpect(jsonPath("$[1].status").value("EM_ATENDIMENTO"));
    }

    private ResultActions agendarCirurgia(long pacienteId, long cirurgiaoId, long salaId, String hora,
                                          int duracao) throws Exception {
        return enviar(post("/cirurgias"), """
                {"pacienteId": %d, "cirurgiaoId": %d, "salaId": %d, "dataPrevista": "%s", "horaPrevista": "%s",
                 "duracaoMinutos": %d, "descricao": "Apendicectomia", "tipo": "ELETIVA"}"""
                .formatted(pacienteId, cirurgiaoId, salaId, DATA, hora, duracao));
    }

    private void cadastrarSala(String numero) throws Exception {
        enviar(post("/salas-cirurgicas"), "{\"numero\": \"" + numero + "\"}").andExpect(status().isCreated());
    }

    @Test
    void cirurgiaNaoConcluiSemIniciarEApareceNoCirurgiao() throws Exception {
        cadastrarSala("S1");
        agendarCirurgia(1, 3, 1, "08:00", 120)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.sala.numero").value("S1"))
                .andExpect(jsonPath("$.duracaoMinutos").value(120));
        // profissional 1 nao e cirurgiao
        agendarCirurgia(1, 1, 1, "14:00", 60).andExpect(status().isUnprocessableEntity());

        mvc.perform(put("/cirurgias/1/concluir")).andExpect(status().isUnprocessableEntity());
        mvc.perform(put("/cirurgias/1/iniciar")).andExpect(status().isOk());
        mvc.perform(put("/cirurgias/1/concluir"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONCLUIDO"));
        mvc.perform(get("/profissionais/3/procedimentos"))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].descricao").value("Apendicectomia"));
    }

    // ---------- disponibilidade e agendamentos

    @Test
    void medicoNaoTemConsultasComPeriodosSobrepostos() throws Exception {
        enviar(post("/pacientes"), "{\"nome\": \"Beto\", \"cpf\": \"222\", \"dataNascimento\": \"1980-01-01\"}");
        agendarRotina("09:00").andExpect(status().isCreated());
        enviar(post("/consultas"), """
                {"tipo": "ROTINA", "pacienteId": 2, "medicoId": 1, "data": "%s", "hora": "09:15",
                 "motivo": "Avaliação"}""".formatted(DATA))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.erro").value(org.hamcrest.Matchers.containsString("Rafael")));
    }

    @Test
    void pacienteNaoTemDoisAtendimentosSimultaneos() throws Exception {
        agendarRotina("09:00").andExpect(status().isCreated());
        // mesmo paciente com a especialista no mesmo horario
        enviar(post("/consultas"), """
                {"tipo": "ESPECIALIZADA", "pacienteId": 1, "medicoId": 2, "data": "%s", "hora": "09:00",
                 "motivo": "Dor no peito", "especialidade": "CARDIOLOGIA"}""".formatted(DATA))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.erro").value(org.hamcrest.Matchers.containsString("paciente Ana")));

        // e tambem nao pode ser operado enquanto esta na consulta
        cadastrarSala("S1");
        agendarCirurgia(1, 3, 1, "08:30", 60).andExpect(status().isUnprocessableEntity());
    }

    @Test
    void salaCirurgicaReservadaNaoRecebeOutroProcedimento() throws Exception {
        cadastrarSala("S1");
        cadastrarSala("S2");
        enviar(post("/pacientes"), "{\"nome\": \"Beto\", \"cpf\": \"222\", \"dataNascimento\": \"1980-01-01\"}");
        enviar(post("/profissionais"), """
                {"nome": "Marta", "registro": "CRM-4", "categoria": "CIRURGIAO", "areaCirurgica": "Geral"}""");

        agendarCirurgia(1, 3, 1, "08:00", 120).andExpect(status().isCreated());
        // outro paciente e outro cirurgiao, mas a sala S1 esta ocupada ate as 10:00
        agendarCirurgia(2, 4, 1, "09:00", 60)
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.erro").value(org.hamcrest.Matchers.containsString("sala cirúrgica S1")));

        mvc.perform(get("/salas-cirurgicas/disponiveis")
                        .param("data", DATA).param("hora", "09:00").param("duracaoMinutos", "60"))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].numero").value("S2"));
        agendarCirurgia(2, 4, 2, "09:00", 60).andExpect(status().isCreated());

        // sala com procedimento pendente nao pode ser removida; ao cancelar, libera
        mvc.perform(delete("/salas-cirurgicas/1")).andExpect(status().isUnprocessableEntity());
        mvc.perform(put("/cirurgias/1/cancelar")).andExpect(status().isOk());
        agendarCirurgia(2, 3, 1, "08:00", 60).andExpect(status().isCreated());
    }

    @Test
    void remarcarParaHorarioProximoNaoConflitaComAPropriaConsulta() throws Exception {
        agendarRotina("09:00");
        enviar(post("/consultas/1/remarcar"), """
                {"data": "%s", "hora": "09:15"}""".formatted(DATA))
                .andExpect(status().isCreated());
    }

    // ---------- quartos e internacoes

    @Test
    void quartoRespeitaCapacidadeDoTipoEOcupacao() throws Exception {
        enviar(post("/quartos"), "{\"numero\": \"301\", \"tipo\": \"UTI\", \"capacidade\": 2}")
                .andExpect(status().isUnprocessableEntity());
        enviar(post("/quartos"), "{\"numero\": \"301\", \"tipo\": \"UTI\", \"capacidade\": 1}")
                .andExpect(status().isCreated());
        enviar(post("/pacientes"), "{\"nome\": \"Beto\", \"cpf\": \"222\", \"dataNascimento\": \"1980-01-01\"}");

        enviar(post("/internacoes"), "{\"pacienteId\": 1, \"medicoId\": 1, \"quartoId\": 1}")
                .andExpect(status().isCreated());
        enviar(post("/internacoes"), "{\"pacienteId\": 2, \"medicoId\": 1, \"quartoId\": 1}")
                .andExpect(status().isUnprocessableEntity());
        mvc.perform(get("/quartos").param("disponiveis", "true")).andExpect(jsonPath("$", hasSize(0)));
        mvc.perform(delete("/quartos/1")).andExpect(status().isUnprocessableEntity());
    }

    @Test
    void trocaDeQuartoEAlta() throws Exception {
        enviar(post("/quartos"), "{\"numero\": \"201\", \"tipo\": \"APARTAMENTO\", \"capacidade\": 1}");
        enviar(post("/quartos"), "{\"numero\": \"202\", \"tipo\": \"ENFERMARIA\", \"capacidade\": 2}");
        enviar(post("/internacoes"), "{\"pacienteId\": 1, \"medicoId\": 1, \"quartoId\": 1}");

        enviar(put("/internacoes/1/trocar-quarto"), "{\"quartoId\": 2}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quarto.numero").value("202"));
        mvc.perform(get("/quartos/1")).andExpect(jsonPath("$.ocupacao").value(0));

        enviar(put("/internacoes/1/alta"), "{}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ALTA_REALIZADA"));
        mvc.perform(get("/quartos/2")).andExpect(jsonPath("$.ocupacao").value(0));
        enviar(put("/internacoes/1/trocar-quarto"), "{\"quartoId\": 1}")
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void altaDevolveAVagaEPermiteNovaInternacaoNoQuarto() throws Exception {
        enviar(post("/quartos"), "{\"numero\": \"301\", \"tipo\": \"UTI\", \"capacidade\": 1}");
        enviar(post("/pacientes"), "{\"nome\": \"Beto\", \"cpf\": \"222\", \"dataNascimento\": \"1980-01-01\"}");
        enviar(post("/internacoes"), "{\"pacienteId\": 1, \"medicoId\": 1, \"quartoId\": 1}");

        mvc.perform(get("/quartos/1"))
                .andExpect(jsonPath("$.disponivel").value(false))
                .andExpect(jsonPath("$.vagasDisponiveis").value(0));
        enviar(post("/internacoes"), "{\"pacienteId\": 2, \"medicoId\": 1, \"quartoId\": 1}")
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.erro").value("O quarto 301 está lotado."));

        enviar(put("/internacoes/1/alta"), "{}").andExpect(status().isOk());
        mvc.perform(get("/quartos/1"))
                .andExpect(jsonPath("$.disponivel").value(true))
                .andExpect(jsonPath("$.vagasDisponiveis").value(1));
        enviar(post("/internacoes"), "{\"pacienteId\": 2, \"medicoId\": 1, \"quartoId\": 1}")
                .andExpect(status().isCreated());
    }

    @Test
    void historicoDaInternacaoMostraQuartosEDatas() throws Exception {
        String entrada = LocalDate.now().toString();
        String troca = LocalDate.now().plusDays(2).toString();
        String alta = LocalDate.now().plusDays(4).toString();
        enviar(post("/quartos"), "{\"numero\": \"301\", \"tipo\": \"UTI\", \"capacidade\": 1}");
        enviar(post("/quartos"), "{\"numero\": \"202\", \"tipo\": \"ENFERMARIA\", \"capacidade\": 4}");
        enviar(post("/pacientes"), "{\"nome\": \"Beto\", \"cpf\": \"222\", \"dataNascimento\": \"1980-01-01\"}");
        enviar(post("/internacoes"), "{\"pacienteId\": 1, \"medicoId\": 1, \"quartoId\": 1}");
        enviar(post("/internacoes"), "{\"pacienteId\": 2, \"medicoId\": 1, \"quartoId\": 2}");

        enviar(put("/internacoes/1/trocar-quarto"), "{\"quartoId\": 2, \"data\": \"%s\"}".formatted(troca))
                .andExpect(status().isOk());
        enviar(put("/internacoes/1/alta"), "{\"dataAlta\": \"%s\"}".formatted(alta))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dataEntrada").value(entrada))
                .andExpect(jsonPath("$.dataAlta").value(alta))
                .andExpect(jsonPath("$.historicoQuartos", hasSize(2)))
                .andExpect(jsonPath("$.historicoQuartos[0].quarto.numero").value("301"))
                .andExpect(jsonPath("$.historicoQuartos[0].dataEntrada").value(entrada))
                .andExpect(jsonPath("$.historicoQuartos[0].dataSaida").value(troca))
                .andExpect(jsonPath("$.historicoQuartos[1].quarto.numero").value("202"))
                .andExpect(jsonPath("$.historicoQuartos[1].dataSaida").value(alta));

        // consulta do historico por paciente e por quarto (inclusive quarto que ja foi deixado)
        mvc.perform(get("/internacoes").param("pacienteId", "1"))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].status").value("ALTA_REALIZADA"));
        mvc.perform(get("/internacoes").param("quartoId", "1")).andExpect(jsonPath("$", hasSize(1)));
        mvc.perform(get("/internacoes").param("quartoId", "2")).andExpect(jsonPath("$", hasSize(2)));

        // quarto vazio mas com historico nao pode ser removido
        mvc.perform(get("/quartos/1")).andExpect(jsonPath("$.ocupacao").value(0));
        mvc.perform(delete("/quartos/1")).andExpect(status().isUnprocessableEntity());
        enviar(post("/quartos"), "{\"numero\": \"999\", \"tipo\": \"UTI\", \"capacidade\": 1}");
        mvc.perform(delete("/quartos/3")).andExpect(status().isNoContent());
    }

    // ---------- pacientes

    @Test
    void pacienteComHistoricoNaoEExcluido() throws Exception {
        enviar(post("/pacientes"), "{\"nome\": \"Caio\", \"cpf\": \"333\", \"dataNascimento\": \"2000-01-01\"}");
        agendarRotina("09:00");

        mvc.perform(delete("/pacientes/1")).andExpect(status().isUnprocessableEntity());
        mvc.perform(delete("/pacientes/2")).andExpect(status().isNoContent());
        mvc.perform(get("/pacientes/2")).andExpect(status().isNotFound());
    }

    @Test
    void cpfRepetidoERecusado() throws Exception {
        enviar(post("/pacientes"), "{\"nome\": \"Outra\", \"cpf\": \"111\", \"dataNascimento\": \"1990-01-01\"}")
                .andExpect(status().isUnprocessableEntity());
    }

    // ---------- consulta, filtragem e indicadores

    /**
     * Pacientes: Ana (1) e Beto (2). Profissionais: Rafael (1, clinico), Helena (2, cardio), Paulo (3, cirurgiao).
     * Consultas: 1 Ana/Rafael 09:00 CONCLUIDA; 2 Beto/Rafael 10:00 AGENDADA; 3 Beto/Helena 11:00 AGENDADA.
     * Emergencias (hoje): 1 Ana BAIXA em atendimento com Rafael; 2 Beto CRITICA aguardando.
     * Cirurgia 1: Ana/Paulo na sala S1 as 14:00. Quartos: 101 enfermaria (2 leitos, vazio), 301 UTI (lotado).
     */
    private void cenarioComAtendimentos() throws Exception {
        enviar(post("/pacientes"), "{\"nome\": \"Beto\", \"cpf\": \"222\", \"dataNascimento\": \"1980-01-01\"}");
        agendarRotina("09:00").andExpect(status().isCreated());
        for (String s : new String[] {"CONFIRMADA", "EM_ATENDIMENTO", "CONCLUIDA"}) {
            enviar(put("/consultas/1/situacao"), "{\"situacao\": \"" + s + "\"}").andExpect(status().isOk());
        }
        enviar(post("/consultas"), """
                {"tipo": "ROTINA", "pacienteId": 2, "medicoId": 1, "data": "%s", "hora": "10:00",
                 "motivo": "Retorno"}""".formatted(DATA)).andExpect(status().isCreated());
        enviar(post("/consultas"), """
                {"tipo": "ESPECIALIZADA", "pacienteId": 2, "medicoId": 2, "data": "%s", "hora": "11:00",
                 "motivo": "Dor no peito", "especialidade": "CARDIOLOGIA"}""".formatted(DATA))
                .andExpect(status().isCreated());

        enviar(post("/emergencias"), "{\"pacienteId\": 1, \"prioridade\": \"BAIXA\", \"queixa\": \"Corte\"}");
        enviar(post("/emergencias"), "{\"pacienteId\": 2, \"prioridade\": \"CRITICA\", \"queixa\": \"Parada\"}");
        enviar(put("/emergencias/1/iniciar"), "{\"medicoId\": 1}").andExpect(status().isOk());

        cadastrarSala("S1");
        agendarCirurgia(1, 3, 1, "14:00", 60).andExpect(status().isCreated());

        enviar(post("/quartos"), "{\"numero\": \"101\", \"tipo\": \"ENFERMARIA\", \"capacidade\": 2}");
        enviar(post("/quartos"), "{\"numero\": \"301\", \"tipo\": \"UTI\", \"capacidade\": 1}");
        enviar(post("/internacoes"), "{\"pacienteId\": 1, \"medicoId\": 1, \"quartoId\": 2}")
                .andExpect(status().isCreated());
    }

    @Test
    void consultaOsAtendimentosDeUmPaciente() throws Exception {
        cenarioComAtendimentos();
        // consulta, emergencia e cirurgia da Ana; a emergencia (hoje) vem primeiro na ordem por data
        mvc.perform(get("/pacientes/1/atendimentos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[0].modalidade").value("EMERGENCIA"))
                .andExpect(jsonPath("$[1].modalidade").value("CONSULTA_ROTINA"))
                .andExpect(jsonPath("$[2].modalidade").value("PROCEDIMENTO_CIRURGICO"));
        mvc.perform(get("/atendimentos").param("pacienteId", "1").param("modalidade", "PROCEDIMENTO_CIRURGICO"))
                .andExpect(jsonPath("$", hasSize(1)));
        mvc.perform(get("/atendimentos").param("pacienteId", "2").param("ordenarPor", "DATA_DESC"))
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[0].hora").value("11:00:00"));
        mvc.perform(get("/pacientes/99/atendimentos")).andExpect(status().isNotFound());
    }

    @Test
    void filtraConsultasPorProfissionalResponsavel() throws Exception {
        cenarioComAtendimentos();
        mvc.perform(get("/consultas").param("medicoId", "1")).andExpect(jsonPath("$", hasSize(2)));
        mvc.perform(get("/consultas").param("medicoId", "1").param("situacao", "AGENDADA"))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].paciente.nome").value("Beto"));
        mvc.perform(get("/consultas").param("medicoId", "2"))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].modalidade").value("CONSULTA_ESPECIALIZADA"));
        // atendimentos de qualquer modalidade do profissional: 2 consultas + 1 emergencia
        mvc.perform(get("/atendimentos").param("profissionalId", "1")).andExpect(jsonPath("$", hasSize(3)));
    }

    @Test
    void filtraAtendimentosPorSituacao() throws Exception {
        cenarioComAtendimentos();
        mvc.perform(get("/atendimentos").param("situacao", "AGENDADA")).andExpect(jsonPath("$", hasSize(2)));
        mvc.perform(get("/atendimentos").param("situacao", "agendado"))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].modalidade").value("PROCEDIMENTO_CIRURGICO"));
        mvc.perform(get("/atendimentos").param("situacao", "EM_ATENDIMENTO"))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].modalidade").value("EMERGENCIA"));
        mvc.perform(get("/atendimentos").param("de", DATA).param("ate", LocalDate.now().toString()))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void consultaQuartosDisponiveisParaInternacao() throws Exception {
        cenarioComAtendimentos();
        mvc.perform(get("/quartos/disponiveis"))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].numero").value("101"));
        mvc.perform(get("/quartos/disponiveis").param("tipo", "UTI")).andExpect(jsonPath("$", hasSize(0)));
        mvc.perform(get("/quartos").param("tipo", "UTI")).andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void ordenaEmergenciasPelaPrioridadeOuPelaChegada() throws Exception {
        enviar(post("/emergencias"), "{\"pacienteId\": 1, \"prioridade\": \"BAIXA\", \"queixa\": \"Corte\"}");
        enviar(post("/emergencias"), "{\"pacienteId\": 1, \"prioridade\": \"ALTA\", \"queixa\": \"Fratura\"}");
        enviar(post("/emergencias"), "{\"pacienteId\": 1, \"prioridade\": \"CRITICA\", \"queixa\": \"Parada\"}");
        enviar(post("/emergencias"), "{\"pacienteId\": 1, \"prioridade\": \"MODERADA\", \"queixa\": \"Febre\"}");

        mvc.perform(get("/emergencias"))
                .andExpect(jsonPath("$[0].prioridade").value("CRITICA"))
                .andExpect(jsonPath("$[1].prioridade").value("ALTA"))
                .andExpect(jsonPath("$[2].prioridade").value("MODERADA"))
                .andExpect(jsonPath("$[3].prioridade").value("BAIXA"));
        mvc.perform(get("/emergencias").param("ordenarPor", "CHEGADA"))
                .andExpect(jsonPath("$[0].queixa").value("Corte"))
                .andExpect(jsonPath("$[3].queixa").value("Febre"));
        mvc.perform(get("/emergencias").param("prioridade", "ALTA")).andExpect(jsonPath("$", hasSize(1)));
        mvc.perform(get("/emergencias").param("ordenarPor", "GRAVIDADE")).andExpect(status().isBadRequest());
    }

    @Test
    void indicadoresGerenciais() throws Exception {
        cenarioComAtendimentos();
        String diaSeguinte = LocalDate.parse(DATA).plusDays(1).toString();

        mvc.perform(get("/indicadores/consultas-realizadas").param("de", DATA).param("ate", DATA))
                .andExpect(jsonPath("$.quantidade").value(1));
        mvc.perform(get("/indicadores/consultas-realizadas").param("de", diaSeguinte))
                .andExpect(jsonPath("$.quantidade").value(0));

        mvc.perform(get("/indicadores/atendimentos-por-modalidade"))
                .andExpect(jsonPath("$.CONSULTA_ROTINA").value(2))
                .andExpect(jsonPath("$.CONSULTA_ESPECIALIZADA").value(1))
                .andExpect(jsonPath("$.EMERGENCIA").value(2))
                .andExpect(jsonPath("$.PROCEDIMENTO_CIRURGICO").value(1));
        mvc.perform(get("/indicadores/atendimentos-por-modalidade").param("de", DATA))
                .andExpect(jsonPath("$.EMERGENCIA").doesNotExist());

        mvc.perform(get("/indicadores/quartos"))
                .andExpect(jsonPath("$.totalQuartos").value(2))
                .andExpect(jsonPath("$.quartosDisponiveis").value(1))
                .andExpect(jsonPath("$.quartosLotados").value(1))
                .andExpect(jsonPath("$.quartosOcupados").value(1))
                .andExpect(jsonPath("$.quartosVazios").value(1))
                .andExpect(jsonPath("$.leitosTotais").value(3))
                .andExpect(jsonPath("$.leitosOcupados").value(1))
                .andExpect(jsonPath("$.leitosLivres").value(2));

        // Rafael: 2 consultas + 1 emergencia; a emergencia sem medico nao conta
        mvc.perform(get("/indicadores/atendimentos-por-profissional"))
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[0].nome").value("Rafael"))
                .andExpect(jsonPath("$[0].quantidade").value(3))
                .andExpect(jsonPath("$[1].nome").value("Helena"))
                .andExpect(jsonPath("$[2].nome").value("Paulo"));

        mvc.perform(get("/indicadores"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.consultasRealizadas.quantidade").value(1))
                .andExpect(jsonPath("$.quartos.totalQuartos").value(2))
                .andExpect(jsonPath("$.atendimentosPorProfissional", hasSize(3)));
    }

    // ---------- excecoes personalizadas

    @Test
    void excecoesPersonalizadasRespondem422ComOTipoDoErro() throws Exception {
        // AtendimentoIndisponivelException: profissional ja ocupado
        agendarRotina("09:00").andExpect(status().isCreated());
        agendarRotina("09:00")
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.tipo").value("AtendimentoIndisponivelException"));

        // ProfissionalIncompativelException: especialidade errada e cirurgia sem cirurgiao
        enviar(post("/consultas"), """
                {"tipo": "ESPECIALIZADA", "pacienteId": 1, "medicoId": 2, "data": "%s", "hora": "15:00",
                 "motivo": "Enxaqueca", "especialidade": "NEUROLOGIA"}""".formatted(DATA))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.tipo").value("ProfissionalIncompativelException"));
        cadastrarSala("S1");
        agendarCirurgia(1, 1, 1, "16:00", 60)
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.tipo").value("ProfissionalIncompativelException"));

        // QuartoSemVagasException e InternacaoSimultaneaException
        enviar(post("/quartos"), "{\"numero\": \"301\", \"tipo\": \"UTI\", \"capacidade\": 1}");
        enviar(post("/quartos"), "{\"numero\": \"302\", \"tipo\": \"UTI\", \"capacidade\": 1}");
        enviar(post("/pacientes"), "{\"nome\": \"Beto\", \"cpf\": \"222\", \"dataNascimento\": \"1980-01-01\"}");
        enviar(post("/internacoes"), "{\"pacienteId\": 1, \"medicoId\": 1, \"quartoId\": 1}")
                .andExpect(status().isCreated());
        enviar(post("/internacoes"), "{\"pacienteId\": 2, \"medicoId\": 1, \"quartoId\": 1}")
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.tipo").value("QuartoSemVagasException"));
        enviar(post("/internacoes"), "{\"pacienteId\": 1, \"medicoId\": 1, \"quartoId\": 2}")
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.tipo").value("InternacaoSimultaneaException"));
    }

    @Test
    void errosForaDasRegrasDeNegocioMantemOStatusCorreto() throws Exception {
        mvc.perform(get("/pacientes/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.tipo").value("NaoEncontradoException"));
        mvc.perform(get("/salas-cirurgicas/disponiveis").param("data", DATA))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erro").value("Informe o parâmetro 'hora'."));
        mvc.perform(delete("/indicadores")).andExpect(status().isMethodNotAllowed());
    }
}
