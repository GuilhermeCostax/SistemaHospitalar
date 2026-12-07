package br.com.hospital.model;

import java.util.ArrayList;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnore;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;

@Entity
@DiscriminatorValue("CIRURGIAO")
public class Cirurgiao extends Profissional {

    private String areaCirurgica;

    // procedimentos que o cirurgiao realizou / vai realizar (lado inverso de ProcedimentoCirurgico.cirurgiao)
    @JsonIgnore
    @OneToMany(mappedBy = "cirurgiao")
    @OrderBy("id")
    private List<ProcedimentoCirurgico> procedimentos = new ArrayList<>();

    protected Cirurgiao() {
    }

    public Cirurgiao(String nome, String registro, String telefone, String email, String areaCirurgica) {
        super(nome, registro, telefone, email);
        this.areaCirurgica = areaCirurgica;
    }

    public String getAreaCirurgica() {
        return areaCirurgica;
    }

    public void setAreaCirurgica(String areaCirurgica) {
        this.areaCirurgica = areaCirurgica;
    }

    @JsonIgnore
    public List<ProcedimentoCirurgico> getProcedimentos() {
        return procedimentos;
    }

    public void registrarProcedimento(ProcedimentoCirurgico procedimento) {
        procedimentos.add(procedimento);
    }

    /** Verdadeiro se ainda existe algum procedimento agendado ou em andamento. */
    public boolean temProcedimentosPendentes() {
        return procedimentos.stream().anyMatch(ProcedimentoCirurgico::estaPendente);
    }

    @Override
    public String getCategoria() {
        return "CIRURGIAO";
    }
}
