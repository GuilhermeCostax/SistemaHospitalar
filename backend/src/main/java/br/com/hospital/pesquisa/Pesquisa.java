package br.com.hospital.pesquisa;

import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.ToIntFunction;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Operacao generica de consulta sobre uma colecao. Os comportamentos sao
 * fornecidos de fora, por interfaces funcionais:
 * <ul>
 *   <li>{@link Criterio} decide quais itens entram (filtragem);</li>
 *   <li>{@link Comparator} decide a ordem (ordenacao);</li>
 *   <li>{@link Function} / {@link ToIntFunction} dizem como agrupar ou somar (processamento).</li>
 * </ul>
 * Assim a mesma classe atende a listagens, filtros e indicadores sem metodos duplicados.
 */
public final class Pesquisa<T> {

    private final Collection<? extends T> itens;
    private Criterio<T> criterio = Criterio.qualquer();
    private Comparator<? super T> ordem;

    private Pesquisa(Collection<? extends T> itens) {
        this.itens = itens;
    }

    public static <T> Pesquisa<T> em(Collection<? extends T> itens) {
        return new Pesquisa<>(itens);
    }

    /** Acrescenta um criterio; varias chamadas se somam (todos precisam ser atendidos). */
    public Pesquisa<T> filtrar(Criterio<? super T> novoCriterio) {
        this.criterio = criterio.e(novoCriterio);
        return this;
    }

    /** Acrescenta o criterio apenas se o valor do filtro foi informado. */
    public <V> Pesquisa<T> filtrarSeInformado(V valor, Function<V, ? extends Criterio<? super T>> fabrica) {
        return valor == null ? this : filtrar(fabrica.apply(valor));
    }

    public Pesquisa<T> ordenar(Comparator<? super T> comparador) {
        this.ordem = comparador;
        return this;
    }

    public List<T> listar() {
        Stream<T> resultado = filtrados();
        if (ordem != null) {
            resultado = resultado.sorted(ordem);
        }
        return resultado.toList();
    }

    public long contar() {
        return filtrados().count();
    }

    /** Soma um valor numerico de cada item filtrado (ex: capacidade dos quartos). */
    public int somar(ToIntFunction<? super T> valor) {
        return filtrados().mapToInt(valor).sum();
    }

    /**
     * Conta os itens filtrados agrupando pela chave que a funcao devolve.
     * Respeita a ordem definida em {@link #ordenar} para a ordem das chaves.
     */
    public <K> Map<K, Long> contarPor(Function<? super T, ? extends K> chave) {
        return listar().stream()
                .collect(Collectors.groupingBy(chave, LinkedHashMap::new, Collectors.counting()));
    }

    private Stream<T> filtrados() {
        return itens.stream().<T>map(item -> item).filter(criterio::aceita);
    }
}
