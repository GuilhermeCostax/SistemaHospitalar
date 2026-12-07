package br.com.hospital.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.NoRepositoryBean;

import br.com.hospital.model.Entidade;

/**
 * Implementacao de {@link Repositorio} sobre o Spring Data JPA. Cada repositorio
 * concreto (ConsultaRepository, QuartoRepository...) so estende esta interface;
 * o Spring gera a classe que conversa com o banco.
 */
@NoRepositoryBean
public interface RepositorioJpa<T extends Entidade> extends JpaRepository<T, Long>, Repositorio<T> {

    @Override
    default List<T> listar() {
        return findAll(Sort.by("id"));
    }

    @Override
    default T salvar(T objeto) {
        return save(objeto);
    }

    @Override
    default Optional<T> buscarPorId(Long id) {
        return findById(id);
    }

    @Override
    default void remover(Long id) {
        deleteById(id);
    }
}
