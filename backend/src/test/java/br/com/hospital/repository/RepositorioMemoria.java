package br.com.hospital.repository;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import br.com.hospital.model.Entidade;

/**
 * Repositorio em memoria (um Map) usado nos testes unitarios dos services,
 * para testar as regras de negocio sem subir o Spring nem o banco de dados.
 */
public class RepositorioMemoria<T extends Entidade> implements Repositorio<T> {

    private final Map<Long, T> dados = new LinkedHashMap<>();
    private long proximoId = 1;

    @Override
    public T salvar(T objeto) {
        if (objeto.getId() == null) {
            objeto.setId(proximoId++);
        }
        dados.put(objeto.getId(), objeto);
        return objeto;
    }

    @Override
    public Optional<T> buscarPorId(Long id) {
        return Optional.ofNullable(dados.get(id));
    }

    @Override
    public List<T> listar() {
        return new ArrayList<>(dados.values());
    }

    @Override
    public void remover(Long id) {
        dados.remove(id);
    }
}
