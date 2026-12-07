package br.com.hospital.pesquisa;

import java.util.Comparator;

import br.com.hospital.model.AtendimentoEmergencia;

/** Ordenacoes da fila de emergencia. Cada constante carrega o seu Comparator. */
public enum OrdemEmergencia {

    /** Mais grave primeiro (CRITICA, ALTA, MODERADA, BAIXA); empate pela ordem de chegada. */
    PRIORIDADE(Comparator.comparingInt((AtendimentoEmergencia e) -> e.getPrioridade().getNivel()).reversed()
            .thenComparing(AtendimentoEmergencia::inicio)
            .thenComparing(AtendimentoEmergencia::getId)),

    /** Ordem de chegada, independente da gravidade. */
    CHEGADA(Comparator.comparing(AtendimentoEmergencia::inicio)
            .thenComparing(AtendimentoEmergencia::getId));

    private final Comparator<AtendimentoEmergencia> comparador;

    OrdemEmergencia(Comparator<AtendimentoEmergencia> comparador) {
        this.comparador = comparador;
    }

    public Comparator<AtendimentoEmergencia> comparador() {
        return comparador;
    }
}
