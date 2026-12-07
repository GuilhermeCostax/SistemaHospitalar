package br.com.hospital.service;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.hospital.repository.Repositorio;
import br.com.hospital.model.Consulta;
import br.com.hospital.dto.FiltroAtendimento;
import br.com.hospital.dto.Indicadores.AtendimentosDoProfissional;
import br.com.hospital.dto.Indicadores.OcupacaoQuartos;
import br.com.hospital.dto.Indicadores.Painel;
import br.com.hospital.dto.Indicadores.QuantidadeNoPeriodo;
import br.com.hospital.exception.RegraNegocioException;
import br.com.hospital.model.Atendimento;
import br.com.hospital.model.Profissional;
import br.com.hospital.model.Quarto;
import br.com.hospital.pesquisa.Criterio;
import br.com.hospital.pesquisa.CriteriosAtendimento;
import br.com.hospital.pesquisa.OrdemAtendimento;
import br.com.hospital.pesquisa.Pesquisa;

/**
 * Indicadores gerenciais. Todos sao montados com a mesma {@link Pesquisa}:
 * muda apenas o comportamento entregue a ela (o criterio, a chave de agrupamento
 * ou o valor somado), sem um metodo de contagem diferente para cada indicador.
 */
@Service
@Transactional
public class IndicadorService {

    private final AtendimentoService atendimentoService;
    private final Repositorio<Consulta> consultaRepository;
    private final Repositorio<Quarto> quartoRepository;

    public IndicadorService(AtendimentoService atendimentoService, Repositorio<Consulta> consultaRepository,
                            Repositorio<Quarto> quartoRepository) {
        this.atendimentoService = atendimentoService;
        this.consultaRepository = consultaRepository;
        this.quartoRepository = quartoRepository;
    }

    /** Consultas concluidas com data entre de e ate (limites opcionais e inclusivos). */
    public QuantidadeNoPeriodo consultasRealizadas(LocalDate de, LocalDate ate) {
        validarPeriodo(de, ate);
        long quantidade = Pesquisa.em(consultaRepository.listar())
                .filtrar(CriteriosAtendimento.realizado())
                .filtrar(CriteriosAtendimento.noPeriodo(de, ate))
                .contar();
        return new QuantidadeNoPeriodo(de, ate, quantidade);
    }

    /** Ex: {"CONSULTA_ROTINA": 3, "EMERGENCIA": 1, ...}, respeitando os filtros informados. */
    public Map<String, Long> atendimentosPorModalidade(FiltroAtendimento filtro) {
        return Pesquisa.em(atendimentoService.todos())
                .filtrar(filtro.criterio())
                .ordenar(OrdemAtendimento.MODALIDADE.comparador())
                .contarPor(Atendimento::getModalidade);
    }

    public OcupacaoQuartos ocupacaoQuartos() {
        List<Quarto> quartos = quartoRepository.listar();
        Criterio<Quarto> todos = Criterio.qualquer();
        Criterio<Quarto> comVaga = Quarto::temVaga;
        Criterio<Quarto> comPaciente = Quarto::estaOcupado;

        int leitosTotais = Pesquisa.em(quartos).somar(Quarto::getCapacidade);
        int leitosOcupados = Pesquisa.em(quartos).somar(Quarto::getOcupacao);
        return new OcupacaoQuartos(
                Pesquisa.em(quartos).filtrar(todos).contar(),
                Pesquisa.em(quartos).filtrar(comVaga).contar(),
                Pesquisa.em(quartos).filtrar(comVaga.negado()).contar(),
                Pesquisa.em(quartos).filtrar(comPaciente).contar(),
                Pesquisa.em(quartos).filtrar(comPaciente.negado()).contar(),
                leitosTotais,
                leitosOcupados,
                leitosTotais - leitosOcupados);
    }

    /** Quantidade de atendimentos de cada profissional, do que mais atendeu para o que menos atendeu. */
    public List<AtendimentosDoProfissional> atendimentosPorProfissional(FiltroAtendimento filtro) {
        Map<Profissional, Long> porProfissional = Pesquisa.em(atendimentoService.todos())
                .filtrar(filtro.criterio())
                .filtrar(a -> a.profissionalResponsavel() != null) // emergencia ainda sem medico nao conta
                .contarPor(Atendimento::profissionalResponsavel);

        return porProfissional.entrySet().stream()
                .map(e -> new AtendimentosDoProfissional(e.getKey().getId(), e.getKey().getNome(),
                        e.getKey().getCategoria(), e.getValue()))
                .sorted(Comparator.comparingLong(AtendimentosDoProfissional::quantidade).reversed()
                        .thenComparing(AtendimentosDoProfissional::nome))
                .toList();
    }

    /** Todos os indicadores de uma vez, para o mesmo periodo. */
    public Painel painel(LocalDate de, LocalDate ate) {
        FiltroAtendimento periodo = new FiltroAtendimento(null, null, null, null, de, ate);
        return new Painel(
                consultasRealizadas(de, ate),
                atendimentosPorModalidade(periodo),
                ocupacaoQuartos(),
                atendimentosPorProfissional(periodo));
    }

    private void validarPeriodo(LocalDate de, LocalDate ate) {
        if (de != null && ate != null && ate.isBefore(de)) {
            throw new RegraNegocioException("A data final do período não pode ser anterior à inicial.");
        }
    }
}
