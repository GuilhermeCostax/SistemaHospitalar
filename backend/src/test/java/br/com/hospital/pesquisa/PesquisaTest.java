package br.com.hospital.pesquisa;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Comparator;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

/** O mecanismo generico recebe os comportamentos (criterio, ordem, agrupamento) como lambdas. */
class PesquisaTest {

    private static final List<String> NOMES = List.of("Ana", "Beto", "Carla", "Bia", "Caio", "Alice");

    @Test
    void semCriterioDevolveTudoNaOrdemOriginal() {
        assertEquals(NOMES, Pesquisa.em(NOMES).listar());
    }

    @Test
    void criteriosSeSomam() {
        Criterio<String> comecaComB = s -> s.startsWith("B");
        Criterio<String> curto = s -> s.length() <= 3;
        assertEquals(List.of("Bia"), Pesquisa.em(NOMES).filtrar(comecaComB).filtrar(curto).listar());
        assertEquals(List.of("Bia"), Pesquisa.em(NOMES).filtrar(comecaComB.e(curto)).listar());
    }

    @Test
    void criterioNegado() {
        Criterio<String> comecaComA = s -> s.startsWith("A");
        assertEquals(4, Pesquisa.em(NOMES).filtrar(comecaComA.negado()).contar());
    }

    @Test
    void filtroNaoInformadoNaoFiltra() {
        String inicial = null;
        assertEquals(6, Pesquisa.em(NOMES)
                .filtrarSeInformado(inicial, i -> (String s) -> s.startsWith(i)).contar());
        assertEquals(2, Pesquisa.em(NOMES)
                .filtrarSeInformado("C", i -> (String s) -> s.startsWith(i)).contar());
    }

    @Test
    void ordenacaoVemDeFora() {
        assertEquals(List.of("Alice", "Ana", "Beto", "Bia", "Caio", "Carla"),
                Pesquisa.em(NOMES).ordenar(Comparator.naturalOrder()).listar());
        // maior nome primeiro; empate (Carla e Alice) resolvido pela ordem alfabetica
        assertEquals(List.of("Alice", "Carla"), Pesquisa.em(NOMES)
                .ordenar(Comparator.comparingInt(String::length).reversed()
                        .thenComparing(Comparator.naturalOrder()))
                .listar().subList(0, 2));
    }

    @Test
    void contaPorChaveESoma() {
        Map<Character, Long> porInicial = Pesquisa.em(NOMES)
                .ordenar(Comparator.naturalOrder())
                .contarPor(s -> s.charAt(0));
        assertEquals(Map.of('A', 2L, 'B', 2L, 'C', 2L), porInicial);
        assertEquals(List.of('A', 'B', 'C'), List.copyOf(porInicial.keySet()));

        assertEquals(24, Pesquisa.em(NOMES).somar(String::length));
    }
}
