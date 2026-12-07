package br.com.hospital.model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import br.com.hospital.enums.StatusInternacao;
import br.com.hospital.exception.RegraNegocioException;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OrderColumn;

/**
 * Internacao de um paciente. Alem do quarto atual, guarda o historico de
 * todos os quartos utilizados, com as datas de entrada e saida de cada um.
 */
@Entity
public class Internacao extends Entidade {

    @ManyToOne(optional = false)
    @JoinColumn(name = "paciente_id")
    private Paciente paciente;
    @ManyToOne(optional = false)
    @JoinColumn(name = "medico_id")
    private Profissional medico;
    @ManyToOne(optional = false)
    @JoinColumn(name = "quarto_id")
    private Quarto quarto;
    @Column(nullable = false)
    private LocalDate dataEntrada;
    private LocalDate previsaoAlta;
    private LocalDate dataAlta;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatusInternacao status = StatusInternacao.EM_ANDAMENTO;
    @Column(length = 2000)
    private String observacoes;
    // quartos por onde o paciente passou, do primeiro ao atual (tabela internacao_passagem)
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "internacao_passagem", joinColumns = @JoinColumn(name = "internacao_id"))
    @OrderColumn(name = "ordem")
    private List<PassagemQuarto> historicoQuartos = new ArrayList<>();

    protected Internacao() {
    }

    public Internacao(Paciente paciente, Profissional medico, Quarto quarto,
                      LocalDate dataEntrada, LocalDate previsaoAlta, String observacoes) {
        this.paciente = paciente;
        this.medico = medico;
        this.quarto = quarto;
        this.dataEntrada = dataEntrada;
        this.previsaoAlta = previsaoAlta;
        this.observacoes = observacoes;
        historicoQuartos.add(new PassagemQuarto(quarto, dataEntrada));
    }

    public void validar() {
        if (previsaoAlta != null && previsaoAlta.isBefore(dataEntrada)) {
            throw new RegraNegocioException("A previsão de alta não pode ser anterior à data de entrada.");
        }
    }

    public void darAlta(LocalDate data) {
        if (status == StatusInternacao.ALTA_REALIZADA) {
            throw new RegraNegocioException("Esta internação já teve alta.");
        }
        if (data.isBefore(dataEntrada)) {
            throw new RegraNegocioException("A data de alta não pode ser anterior à data de entrada.");
        }
        validarSaidaDoQuartoAtual(data);
        passagemAtual().encerrar(data);
        this.dataAlta = data;
        this.status = StatusInternacao.ALTA_REALIZADA;
        quarto.liberar(); // a alta devolve a vaga ao quarto
    }

    /** Troca de quarto com data de hoje. */
    public void trocarQuarto(Quarto novoQuarto) {
        trocarQuarto(novoQuarto, LocalDate.now());
    }

    /**
     * Move o paciente para outro quarto: ocupa o novo antes de liberar o antigo,
     * encerra a passagem pelo quarto atual e abre uma nova no historico.
     */
    public void trocarQuarto(Quarto novoQuarto, LocalDate data) {
        if (status != StatusInternacao.EM_ANDAMENTO) {
            throw new RegraNegocioException("Só é possível trocar o quarto de uma internação em andamento.");
        }
        if (novoQuarto == null) {
            throw new RegraNegocioException("Informe o novo quarto.");
        }
        if (novoQuarto == quarto) {
            throw new RegraNegocioException("O paciente já está no quarto " + quarto.getNumero() + ".");
        }
        validarSaidaDoQuartoAtual(data);
        novoQuarto.ocupar(); // lanca erro se o novo quarto estiver lotado
        quarto.liberar();
        passagemAtual().encerrar(data);
        historicoQuartos.add(new PassagemQuarto(novoQuarto, data));
        quarto = novoQuarto;
    }

    // confere a data antes de mexer na ocupacao dos quartos, para nao deixar nada pela metade
    private void validarSaidaDoQuartoAtual(LocalDate data) {
        if (data == null) {
            throw new RegraNegocioException("Informe a data.");
        }
        if (data.isBefore(passagemAtual().getDataEntrada())) {
            throw new RegraNegocioException("A data não pode ser anterior à entrada no quarto atual ("
                    + passagemAtual().getDataEntrada() + ").");
        }
    }

    private PassagemQuarto passagemAtual() {
        return historicoQuartos.get(historicoQuartos.size() - 1);
    }

    /** Verdadeiro se o paciente passou pelo quarto em algum momento desta internacao. */
    public boolean usouQuarto(Long quartoId) {
        return historicoQuartos.stream().anyMatch(p -> p.getQuarto().getId().equals(quartoId));
    }

    public List<PassagemQuarto> getHistoricoQuartos() {
        return Collections.unmodifiableList(historicoQuartos);
    }

    public void atualizar(LocalDate novaPrevisaoAlta, String novasObservacoes) {
        if (status != StatusInternacao.EM_ANDAMENTO) {
            throw new RegraNegocioException("Uma internação com alta realizada não pode ser alterada.");
        }
        if (novaPrevisaoAlta != null && novaPrevisaoAlta.isBefore(dataEntrada)) {
            throw new RegraNegocioException("A previsão de alta não pode ser anterior à data de entrada.");
        }
        this.previsaoAlta = novaPrevisaoAlta;
        this.observacoes = novasObservacoes;
    }

    public boolean estaEmAndamento() {
        return status == StatusInternacao.EM_ANDAMENTO;
    }

    public Paciente getPaciente() {
        return paciente;
    }

    public Profissional getMedico() {
        return medico;
    }

    public Quarto getQuarto() {
        return quarto;
    }

    public LocalDate getDataEntrada() {
        return dataEntrada;
    }

    public LocalDate getPrevisaoAlta() {
        return previsaoAlta;
    }

    public LocalDate getDataAlta() {
        return dataAlta;
    }

    public StatusInternacao getStatus() {
        return status;
    }

    public String getObservacoes() {
        return observacoes;
    }
}
