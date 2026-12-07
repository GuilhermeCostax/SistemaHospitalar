package br.com.hospital.model;

import br.com.hospital.exception.RegraNegocioException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;

/**
 * Sala onde os procedimentos cirurgicos acontecem. Uma sala nao pode receber
 * dois procedimentos cujos periodos se sobreponham (verificado na agenda).
 */
@Entity
public class SalaCirurgica extends Entidade {

    @Column(nullable = false, unique = true)
    private String numero;
    private String descricao;

    protected SalaCirurgica() {
    }

    public SalaCirurgica(String numero, String descricao) {
        atualizar(numero, descricao);
    }

    public void atualizar(String numero, String descricao) {
        if (numero == null || numero.isBlank()) {
            throw new RegraNegocioException("Informe o número da sala cirúrgica.");
        }
        this.numero = numero;
        this.descricao = descricao;
    }

    public String getNumero() {
        return numero;
    }

    public String getDescricao() {
        return descricao;
    }
}
