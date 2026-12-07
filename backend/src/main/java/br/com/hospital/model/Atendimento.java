package br.com.hospital.model;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

import com.fasterxml.jackson.annotation.JsonProperty;

import br.com.hospital.exception.RegraNegocioException;
import jakarta.persistence.Column;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MappedSuperclass;

/**
 * Classe base das modalidades de atendimento. Guarda o que e comum
 * (paciente, data, hora, observacoes) e obriga cada modalidade a
 * implementar a propria validacao.
 * No banco, cada modalidade tem a sua tabela com estas colunas em comum.
 */
@MappedSuperclass
public abstract class Atendimento extends Entidade {

    @ManyToOne(optional = false)
    @JoinColumn(name = "paciente_id")
    protected Paciente paciente;
    @Column(name = "data_atendimento", nullable = false)
    protected LocalDate data;
    @Column(name = "hora_atendimento", nullable = false)
    protected LocalTime hora;
    @Column(length = 2000)
    protected String observacoes;

    protected Atendimento() {
    }

    public Atendimento(Paciente paciente, LocalDate data, LocalTime hora) {
        this.paciente = paciente;
        this.data = data;
        this.hora = hora;
    }

    /** Cada modalidade verifica suas proprias condicoes e lanca RegraNegocioException se algo estiver errado. */
    public abstract void validarCondicoes();

    @JsonProperty("modalidade")
    public abstract String getModalidade();

    /** Quanto tempo o atendimento reserva na agenda a partir da data e hora. */
    protected abstract Duration duracaoPrevista();

    /** Profissional que responde pelo atendimento (pode ser nulo enquanto nao foi definido). */
    @JsonProperty("profissional")
    public abstract Profissional profissionalResponsavel();

    /** Verdadeiro enquanto o atendimento ainda reserva o horario (nao foi concluido nem cancelado). */
    public abstract boolean ocupaAgenda();

    /** Nome da situacao/status atual, para filtrar atendimentos de qualquer modalidade. */
    @JsonProperty("situacaoAtual")
    public abstract String situacaoAtual();

    /** Verdadeiro se o atendimento ja aconteceu por completo (concluido). */
    public abstract boolean foiRealizado();

    public LocalDateTime inicio() {
        return LocalDateTime.of(data, hora);
    }

    public LocalDateTime fim() {
        return inicio().plus(duracaoPrevista());
    }

    /** Verdadeiro se o periodo deste atendimento cruza o intervalo [inicio, fim). */
    public boolean sobrepoe(LocalDateTime outroInicio, LocalDateTime outroFim) {
        return inicio().isBefore(outroFim) && outroInicio.isBefore(fim());
    }

    public boolean sobrepoe(Atendimento outro) {
        return sobrepoe(outro.inicio(), outro.fim());
    }

    /** Periodo em texto para as mensagens de erro, ex: "10/12/2026 das 09:00 às 09:30". */
    public String descreverPeriodo() {
        DateTimeFormatter dia = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        DateTimeFormatter horario = DateTimeFormatter.ofPattern("HH:mm");
        return inicio().format(dia) + " das " + inicio().format(horario) + " às " + fim().format(horario);
    }

    // validacoes que todas as modalidades usam
    protected void validarCamposComuns() {
        if (paciente == null) {
            throw new RegraNegocioException("O atendimento precisa de um paciente.");
        }
        if (data == null || hora == null) {
            throw new RegraNegocioException("O atendimento precisa de data e horário.");
        }
    }

    public Paciente getPaciente() {
        return paciente;
    }

    public LocalDate getData() {
        return data;
    }

    public LocalTime getHora() {
        return hora;
    }

    public String getObservacoes() {
        return observacoes;
    }
}
