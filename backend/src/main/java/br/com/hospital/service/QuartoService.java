package br.com.hospital.service;

import java.util.Comparator;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.hospital.dto.QuartoRequest;
import br.com.hospital.enums.TipoQuarto;
import br.com.hospital.exception.NaoEncontradoException;
import br.com.hospital.exception.RegraNegocioException;
import br.com.hospital.model.Internacao;
import br.com.hospital.model.Quarto;
import br.com.hospital.pesquisa.Criterio;
import br.com.hospital.pesquisa.Pesquisa;
import br.com.hospital.repository.Repositorio;

@Service
@Transactional
public class QuartoService {

    private final Repositorio<Quarto> repository;
    private final Repositorio<Internacao> internacaoRepository;

    public QuartoService(Repositorio<Quarto> repository, Repositorio<Internacao> internacaoRepository) {
        this.repository = repository;
        this.internacaoRepository = internacaoRepository;
    }

    /** Lista os quartos pelo numero; os filtros sao opcionais (so com vaga e/ou de um tipo). */
    public List<Quarto> listar(boolean apenasDisponiveis, TipoQuarto tipo) {
        Criterio<Quarto> comVaga = Quarto::temVaga;
        return Pesquisa.em(repository.listar())
                .filtrar(apenasDisponiveis ? comVaga : Criterio.qualquer())
                .filtrarSeInformado(tipo, t -> (Quarto q) -> q.getTipo() == t)
                .ordenar(Comparator.comparing(Quarto::getNumero))
                .listar();
    }

    public Quarto buscar(Long id) {
        return repository.buscarPorId(id)
                .orElseThrow(() -> new NaoEncontradoException("Quarto " + id + " não encontrado."));
    }

    public Quarto cadastrar(QuartoRequest dados) {
        validarNumeroUnico(dados.numero(), null);
        // o construtor do Quarto confere a capacidade em relacao ao tipo
        Quarto quarto = new Quarto(dados.numero(), dados.andar(), dados.tipo(), dados.capacidade());
        return repository.salvar(quarto);
    }

    public Quarto atualizar(Long id, QuartoRequest dados) {
        Quarto quarto = buscar(id);
        validarNumeroUnico(dados.numero(), id);
        quarto.atualizar(dados.numero(), dados.andar(), dados.tipo(), dados.capacidade());
        return repository.salvar(quarto);
    }

    public void remover(Long id) {
        Quarto quarto = buscar(id);
        if (quarto.estaOcupado()) {
            throw new RegraNegocioException("O quarto " + quarto.getNumero() + " possui pacientes internados.");
        }
        // o historico das internacoes precisa continuar apontando para o quarto utilizado
        boolean temHistorico = internacaoRepository.listar().stream().anyMatch(i -> i.usouQuarto(id));
        if (temHistorico) {
            throw new RegraNegocioException("O quarto " + quarto.getNumero()
                    + " consta no histórico de internações e não pode ser removido.");
        }
        repository.remover(id);
    }

    private void validarNumeroUnico(String numero, Long idIgnorado) {
        boolean numeroRepetido = repository.listar().stream()
                .filter(q -> !q.getId().equals(idIgnorado))
                .anyMatch(q -> q.getNumero().equals(numero));
        if (numeroRepetido) {
            throw new RegraNegocioException("Já existe um quarto com o número " + numero + ".");
        }
    }
}
