package br.com.hospital.model;

import com.fasterxml.jackson.annotation.JsonProperty;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorColumn;
import jakarta.persistence.Entity;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;

/**
 * Dados comuns a todos os profissionais da saude. As categorias
 * (clinico geral, especialista e cirurgiao) herdam desta classe.
 * No banco ficam todos na tabela "profissional"; a coluna "categoria" diz a subclasse.
 */
@Entity
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
@DiscriminatorColumn(name = "categoria")
public abstract class Profissional extends Pessoa {

    @Column(nullable = false, unique = true)
    protected String registro;

    protected Profissional() {
    }

    public Profissional(String nome, String registro, String telefone, String email) {
        super(nome, telefone, email);
        this.registro = registro;
    }

    public String getRegistro() {
        return registro;
    }

    public void setRegistro(String registro) {
        this.registro = registro;
    }

    /** Nome da categoria, aparece no JSON como "categoria". */
    @JsonProperty("categoria")
    public abstract String getCategoria();
}
