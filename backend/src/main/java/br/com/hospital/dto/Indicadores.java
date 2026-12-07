package br.com.hospital.dto;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/** Respostas dos indicadores gerenciais. */
public final class Indicadores {

    private Indicadores() {
    }

    public record QuantidadeNoPeriodo(LocalDate de, LocalDate ate, long quantidade) {
    }

    public record OcupacaoQuartos(
            long totalQuartos,
            long quartosDisponiveis,
            long quartosLotados,
            long quartosOcupados,
            long quartosVazios,
            int leitosTotais,
            int leitosOcupados,
            int leitosLivres) {
    }

    public record AtendimentosDoProfissional(Long profissionalId, String nome, String categoria, long quantidade) {
    }

    public record Painel(
            QuantidadeNoPeriodo consultasRealizadas,
            Map<String, Long> atendimentosPorModalidade,
            OcupacaoQuartos quartos,
            List<AtendimentosDoProfissional> atendimentosPorProfissional) {
    }
}
