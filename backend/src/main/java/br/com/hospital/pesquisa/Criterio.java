package br.com.hospital.pesquisa;

import java.util.function.Function;

/**
 * Comportamento de filtragem: diz se um item atende a uma condicao.
 * Cada filtro do sistema (por paciente, por situacao, por periodo...) e um
 * Criterio escrito como lambda e entregue a {@link Pesquisa}, entao nao existe
 * um metodo de busca diferente para cada combinacao de filtros.
 */
@FunctionalInterface
public interface Criterio<T> {

    boolean aceita(T item);

    /** Combina dois criterios: o item precisa atender aos dois. */
    default Criterio<T> e(Criterio<? super T> outro) {
        return item -> aceita(item) && outro.aceita(item);
    }

    /** Inverte o criterio. */
    default Criterio<T> negado() {
        return item -> !aceita(item);
    }

    /** Criterio que aceita qualquer item (filtro nao informado). */
    static <T> Criterio<T> qualquer() {
        return item -> true;
    }

    /**
     * Monta o criterio so se o valor do filtro foi informado; sem valor, aceita tudo.
     * Ex: {@code seInformado(pacienteId, CriteriosAtendimento::doPaciente)}.
     */
    static <T, V> Criterio<T> seInformado(V valor, Function<V, ? extends Criterio<T>> criterio) {
        return valor == null ? qualquer() : criterio.apply(valor);
    }
}
