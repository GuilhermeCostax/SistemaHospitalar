package br.com.hospital.pesquisa;

import java.util.Comparator;

import br.com.hospital.model.Atendimento;

/**
 * Ordenacoes disponiveis para listas de atendimentos. Cada constante carrega
 * o seu Comparator (interface funcional); a API recebe o nome em ?ordenarPor=.
 */
public enum OrdemAtendimento {

    DATA(Comparator.comparing(Atendimento::inicio)),
    DATA_DESC(Comparator.comparing(Atendimento::inicio).reversed()),
    PACIENTE(Comparator.comparing((Atendimento a) -> a.getPaciente().getNome(), String.CASE_INSENSITIVE_ORDER)
            .thenComparing(Atendimento::inicio)),
    MODALIDADE(Comparator.comparing(Atendimento::getModalidade).thenComparing(Atendimento::inicio));

    private final Comparator<Atendimento> comparador;

    OrdemAtendimento(Comparator<Atendimento> comparador) {
        this.comparador = comparador;
    }

    public Comparator<Atendimento> comparador() {
        return comparador;
    }
}
