package br.com.hospital.model;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;

import br.com.hospital.enums.PrioridadeEmergencia;
import br.com.hospital.enums.StatusEmergencia;
import br.com.hospital.exception.RegraNegocioException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "emergencia")
public class AtendimentoEmergencia extends Atendimento {

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PrioridadeEmergencia prioridade;
    @Column(length = 1000)
    private String queixa;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatusEmergencia status = StatusEmergencia.AGUARDANDO_AVALIACAO;
    // o medico so e definido quando o atendimento comeca
    @ManyToOne
    @JoinColumn(name = "medico_id")
    private Profissional medico;

    protected AtendimentoEmergencia() {
    }

    public AtendimentoEmergencia(Paciente paciente, PrioridadeEmergencia prioridade, String queixa) {
        // emergencia acontece na hora do registro
        super(paciente, LocalDate.now(), LocalTime.now().withNano(0));
        this.prioridade = prioridade;
        this.queixa = queixa;
    }

    @Override
    public void validarCondicoes() {
        validarCamposComuns();
        if (prioridade == null) {
            throw new RegraNegocioException("O atendimento de emergência precisa de uma prioridade.");
        }
        if (queixa == null || queixa.isBlank()) {
            throw new RegraNegocioException("Informe a queixa do paciente.");
        }
    }

    public void iniciar(Profissional medico) {
        if (status != StatusEmergencia.AGUARDANDO_AVALIACAO) {
            throw new RegraNegocioException("Só é possível iniciar um atendimento que está aguardando avaliação.");
        }
        if (medico == null) {
            throw new RegraNegocioException("Informe o médico que fará o atendimento.");
        }
        this.medico = medico;
        this.status = StatusEmergencia.EM_ATENDIMENTO;
    }

    public void concluir() {
        if (status != StatusEmergencia.EM_ATENDIMENTO) {
            throw new RegraNegocioException("Só é possível concluir um atendimento que foi iniciado.");
        }
        this.status = StatusEmergencia.CONCLUIDO;
    }

    @Override
    public String getModalidade() {
        return "EMERGENCIA";
    }

    // a emergencia nao e agendada: acontece na chegada do paciente e nao reserva horario na agenda
    @Override
    protected Duration duracaoPrevista() {
        return Duration.ZERO;
    }

    @Override
    public Profissional profissionalResponsavel() {
        return medico;
    }

    @Override
    public boolean ocupaAgenda() {
        return false;
    }

    @Override
    public String situacaoAtual() {
        return status.name();
    }

    @Override
    public boolean foiRealizado() {
        return status == StatusEmergencia.CONCLUIDO;
    }

    public PrioridadeEmergencia getPrioridade() {
        return prioridade;
    }

    public String getQueixa() {
        return queixa;
    }

    public StatusEmergencia getStatus() {
        return status;
    }

    public Profissional getMedico() {
        return medico;
    }
}
