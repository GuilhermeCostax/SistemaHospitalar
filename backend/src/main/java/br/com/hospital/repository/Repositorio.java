package br.com.hospital.repository;

import java.util.List;
import java.util.Optional;

import br.com.hospital.model.Entidade;

/**
 * Operacoes de persistencia que os services usam. Os services dependem so desta
 * interface: em producao quem a implementa e o Spring Data JPA (banco de dados) e,
 * nos testes unitarios, um repositorio em memoria, sem precisar subir banco.
 */
public interface Repositorio<T extends Entidade> {

    /** Todos os registros, em ordem de cadastro (id). */
    List<T> listar();

    /** Insere (sem id) ou atualiza (com id) e devolve o objeto salvo. */
    T salvar(T objeto);

    Optional<T> buscarPorId(Long id);

    void remover(Long id);
}
