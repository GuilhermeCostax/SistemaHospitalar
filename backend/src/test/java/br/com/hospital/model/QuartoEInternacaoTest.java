package br.com.hospital.model;

import static br.com.hospital.model.Fixtures.*;
import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import br.com.hospital.enums.StatusInternacao;
import br.com.hospital.enums.TipoQuarto;
import br.com.hospital.exception.QuartoSemVagasException;
import br.com.hospital.exception.RegraNegocioException;

class QuartoEInternacaoTest {

    private static final LocalDate HOJE = LocalDate.now();

    private Internacao internar(Quarto quarto) {
        quarto.ocupar();
        return new Internacao(paciente(), clinico(), quarto, HOJE, HOJE.plusDays(3), null);
    }

    // ---- tipos de quarto

    @Test
    void capacidadeRespeitaOMaximoDoTipo() {
        assertDoesNotThrow(() -> quarto(TipoQuarto.ENFERMARIA, 4));
        assertThrows(RegraNegocioException.class, () -> quarto(TipoQuarto.APARTAMENTO, 2));
        assertThrows(RegraNegocioException.class, () -> quarto(TipoQuarto.UTI, 2));
        assertThrows(RegraNegocioException.class, () -> quarto(TipoQuarto.ENFERMARIA, 0));
    }

    @Test
    void quartoLotadoNaoAceitaMaisPacientes() {
        Quarto quarto = quarto(TipoQuarto.ENFERMARIA, 2);
        quarto.ocupar();
        quarto.ocupar();
        assertFalse(quarto.temVaga());
        assertThrows(QuartoSemVagasException.class, quarto::ocupar);
        assertEquals(2, quarto.getOcupacao());
    }

    @Test
    void capacidadeNaoPodeFicarMenorQueOcupacao() {
        Quarto quarto = quarto(TipoQuarto.ENFERMARIA, 3);
        quarto.ocupar();
        quarto.ocupar();
        assertThrows(RegraNegocioException.class,
                () -> quarto.atualizar(quarto.getNumero(), "1º andar", TipoQuarto.ENFERMARIA, 1));
        quarto.atualizar(quarto.getNumero(), "1º andar", TipoQuarto.ENFERMARIA, 2);
        assertEquals(2, quarto.getCapacidade());
    }

    @Test
    void valorDaDiariaVemDoTipo() {
        assertEquals(TipoQuarto.UTI.getValorDiaria(), quarto(TipoQuarto.UTI, 1).getValorDiaria());
    }

    // ---- internacao

    @Test
    void previsaoDeAltaNaoPodeSerAnteriorAEntrada() {
        Internacao internacao = new Internacao(paciente(), clinico(), quarto(TipoQuarto.UTI, 1),
                HOJE, HOJE.minusDays(1), null);
        assertThrows(RegraNegocioException.class, internacao::validar);
    }

    @Test
    void altaLiberaOQuartoESoAconteceUmaVez() {
        Quarto quarto = quarto(TipoQuarto.APARTAMENTO, 1);
        Internacao internacao = internar(quarto);
        assertFalse(quarto.temVaga());

        internacao.darAlta(HOJE.plusDays(1));
        assertEquals(StatusInternacao.ALTA_REALIZADA, internacao.getStatus());
        assertTrue(quarto.temVaga());
        assertThrows(RegraNegocioException.class, () -> internacao.darAlta(HOJE.plusDays(2)));
    }

    @Test
    void altaNaoPodeSerAntesDaEntrada() {
        Internacao internacao = internar(quarto(TipoQuarto.UTI, 1));
        assertThrows(RegraNegocioException.class, () -> internacao.darAlta(HOJE.minusDays(1)));
    }

    @Test
    void trocaDeQuartoOcupaONovoELiberaOAntigo() {
        Quarto antigo = quarto(TipoQuarto.APARTAMENTO, 1);
        Quarto novo = quarto(TipoQuarto.ENFERMARIA, 2);
        Internacao internacao = internar(antigo);

        internacao.trocarQuarto(novo);

        assertSame(novo, internacao.getQuarto());
        assertEquals(0, antigo.getOcupacao());
        assertEquals(1, novo.getOcupacao());
    }

    @Test
    void trocaParaQuartoLotadoMantemOQuartoAtual() {
        Quarto antigo = quarto(TipoQuarto.APARTAMENTO, 1);
        Quarto lotado = quarto(TipoQuarto.UTI, 1);
        lotado.ocupar();
        Internacao internacao = internar(antigo);

        assertThrows(QuartoSemVagasException.class, () -> internacao.trocarQuarto(lotado));
        assertSame(antigo, internacao.getQuarto());
        assertEquals(1, antigo.getOcupacao());
    }

    // ---- historico de quartos

    @Test
    void historicoGuardaQuartosEDatasDeEntradaESaida() {
        Quarto primeiro = quarto(TipoQuarto.UTI, 1);
        Quarto segundo = quarto(TipoQuarto.ENFERMARIA, 4);
        Internacao internacao = internar(primeiro);

        internacao.trocarQuarto(segundo, HOJE.plusDays(2));
        internacao.darAlta(HOJE.plusDays(5));

        assertEquals(2, internacao.getHistoricoQuartos().size());
        PassagemQuarto naUti = internacao.getHistoricoQuartos().get(0);
        PassagemQuarto naEnfermaria = internacao.getHistoricoQuartos().get(1);

        assertSame(primeiro, naUti.getQuarto());
        assertEquals(HOJE, naUti.getDataEntrada());
        assertEquals(HOJE.plusDays(2), naUti.getDataSaida());

        assertSame(segundo, naEnfermaria.getQuarto());
        assertEquals(HOJE.plusDays(2), naEnfermaria.getDataEntrada());
        assertEquals(HOJE.plusDays(5), naEnfermaria.getDataSaida());
        assertFalse(naEnfermaria.isAtual());

        assertTrue(internacao.usouQuarto(primeiro.getId()));
        assertTrue(primeiro.temVaga());
        assertTrue(segundo.temVaga());
    }

    @Test
    void passagemAtualFicaSemDataDeSaida() {
        Internacao internacao = internar(quarto(TipoQuarto.APARTAMENTO, 1));
        PassagemQuarto atual = internacao.getHistoricoQuartos().get(0);
        assertTrue(atual.isAtual());
        assertNull(atual.getDataSaida());
    }

    @Test
    void trocaComDataAnteriorAEntradaNoQuartoNaoMexeNaOcupacao() {
        Quarto antigo = quarto(TipoQuarto.APARTAMENTO, 1);
        Quarto novo = quarto(TipoQuarto.ENFERMARIA, 2);
        Internacao internacao = internar(antigo);

        assertThrows(RegraNegocioException.class, () -> internacao.trocarQuarto(novo, HOJE.minusDays(1)));
        assertSame(antigo, internacao.getQuarto());
        assertEquals(1, antigo.getOcupacao());
        assertEquals(0, novo.getOcupacao());
        assertEquals(1, internacao.getHistoricoQuartos().size());
    }

    @Test
    void altaNaoPodeSerAntesDaEntradaNoQuartoAtual() {
        Quarto antigo = quarto(TipoQuarto.APARTAMENTO, 1);
        Quarto novo = quarto(TipoQuarto.ENFERMARIA, 2);
        Internacao internacao = internar(antigo);
        internacao.trocarQuarto(novo, HOJE.plusDays(3));

        assertThrows(RegraNegocioException.class, () -> internacao.darAlta(HOJE.plusDays(1)));
        assertEquals(1, novo.getOcupacao());
        assertEquals(StatusInternacao.EM_ANDAMENTO, internacao.getStatus());
    }

    @Test
    void historicoNaoPodeSerAlteradoPorFora() {
        Internacao internacao = internar(quarto(TipoQuarto.UTI, 1));
        assertThrows(UnsupportedOperationException.class, () -> internacao.getHistoricoQuartos().clear());
    }

    @Test
    void naoTrocaQuartoParaOMesmoNemDepoisDaAlta() {
        Quarto quarto = quarto(TipoQuarto.ENFERMARIA, 2);
        Internacao internacao = internar(quarto);
        assertThrows(RegraNegocioException.class, () -> internacao.trocarQuarto(quarto));

        internacao.darAlta(HOJE);
        assertThrows(RegraNegocioException.class,
                () -> internacao.trocarQuarto(quarto(TipoQuarto.UTI, 1)));
        assertThrows(RegraNegocioException.class, () -> internacao.atualizar(HOJE.plusDays(5), "x"));
    }
}
