package br.com.hospital.model;

import br.com.hospital.enums.Especialidade;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;

@Entity
@DiscriminatorValue("ESPECIALISTA")
public class MedicoEspecialista extends Profissional {

    @Enumerated(EnumType.STRING)
    private Especialidade especialidade;

    protected MedicoEspecialista() {
    }

    public MedicoEspecialista(String nome, String registro, String telefone, String email, Especialidade especialidade) {
        super(nome, registro, telefone, email);
        this.especialidade = especialidade;
    }

    public Especialidade getEspecialidade() {
        return especialidade;
    }

    public void setEspecialidade(Especialidade especialidade) {
        this.especialidade = especialidade;
    }

    @Override
    public String getCategoria() {
        return "ESPECIALISTA";
    }
}
