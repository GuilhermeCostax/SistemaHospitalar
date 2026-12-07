package br.com.hospital.model;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

@Entity
@DiscriminatorValue("CLINICO_GERAL")
public class ClinicoGeral extends Profissional {

    protected ClinicoGeral() {
    }

    public ClinicoGeral(String nome, String registro, String telefone, String email) {
        super(nome, registro, telefone, email);
    }

    @Override
    public String getCategoria() {
        return "CLINICO_GERAL";
    }
}
