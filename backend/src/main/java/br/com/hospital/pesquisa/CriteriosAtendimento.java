package br.com.hospital.pesquisa;

import java.time.LocalDate;
import java.util.Objects;

import br.com.hospital.model.Atendimento;

/**
 * Criterios prontos para qualquer modalidade de atendimento (consulta,
 * emergencia ou procedimento cirurgico). Como Consulta, AtendimentoEmergencia e
 * ProcedimentoCirurgico herdam de Atendimento, os mesmos criterios servem a todos.
 */
public final class CriteriosAtendimento {

    private CriteriosAtendimento() {
    }

    public static Criterio<Atendimento> doPaciente(Long pacienteId) {
        return a -> a.getPaciente() != null && Objects.equals(a.getPaciente().getId(), pacienteId);
    }

    public static Criterio<Atendimento> doProfissional(Long profissionalId) {
        return a -> a.profissionalResponsavel() != null
                && Objects.equals(a.profissionalResponsavel().getId(), profissionalId);
    }

    /** Situacao pelo nome, ex: AGENDADA, CONCLUIDA, EM_ATENDIMENTO, CANCELADO. */
    public static Criterio<Atendimento> comSituacao(String situacao) {
        return a -> a.situacaoAtual().equalsIgnoreCase(situacao.trim());
    }

    /** Modalidade pelo nome, ex: CONSULTA_ROTINA, EMERGENCIA, PROCEDIMENTO_CIRURGICO. */
    public static Criterio<Atendimento> daModalidade(String modalidade) {
        return a -> a.getModalidade().equalsIgnoreCase(modalidade.trim());
    }

    /** Atendimentos cuja data esta entre de e ate (inclusive); limite nulo deixa o periodo aberto. */
    public static Criterio<Atendimento> noPeriodo(LocalDate de, LocalDate ate) {
        return a -> (de == null || !a.getData().isBefore(de)) && (ate == null || !a.getData().isAfter(ate));
    }

    public static Criterio<Atendimento> realizado() {
        return Atendimento::foiRealizado;
    }
}
