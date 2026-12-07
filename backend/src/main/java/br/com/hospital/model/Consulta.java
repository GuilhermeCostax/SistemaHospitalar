package br.com.hospital.model;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import br.com.hospital.enums.SituacaoConsulta;
import br.com.hospital.exception.RegraNegocioException;
import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorColumn;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;

/** Consultas de rotina e especializadas ficam na tabela "consulta"; "tipo_consulta" diz qual e qual. */
@Entity
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
@DiscriminatorColumn(name = "tipo_consulta")
public abstract class Consulta extends Atendimento {

    /** Tempo que uma consulta reserva na agenda do medico e do paciente. */
    public static final Duration DURACAO = Duration.ofMinutes(30);

    @ManyToOne(optional = false)
    @JoinColumn(name = "medico_id")
    protected Profissional medico;
    @Column(length = 1000)
    protected String motivo;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    protected SituacaoConsulta situacao = SituacaoConsulta.AGENDADA;
    // ligacao entre a consulta original e a consulta gerada pela remarcacao
    private Long consultaOrigemId;
    private Long remarcadaParaId;

    protected Consulta() {
    }

    public Consulta(Paciente paciente, Profissional medico, LocalDate data, LocalTime hora, String motivo) {
        super(paciente, data, hora);
        this.medico = medico;
        this.motivo = motivo;
    }

    @Override
    public void validarCondicoes() {
        validarCamposComuns();
        if (medico == null) {
            throw new RegraNegocioException("A consulta precisa de um médico responsável.");
        }
        if (motivo == null || motivo.isBlank()) {
            throw new RegraNegocioException("A consulta precisa de um motivo.");
        }
        if (LocalDateTime.of(data, hora).isBefore(LocalDateTime.now())) {
            throw new RegraNegocioException("Não é possível agendar uma consulta no passado.");
        }
    }

    public void mudarSituacao(SituacaoConsulta nova) {
        if (!situacao.podeIrPara(nova)) {
            throw new RegraNegocioException("Não é possível mudar a consulta de '"
                    + situacao.getDescricao() + "' para '" + nova.getDescricao() + "'.");
        }
        situacao = nova;
    }

    // observacoes so podem ser registradas durante ou depois do atendimento
    public void registrarObservacoes(String texto) {
        if (situacao != SituacaoConsulta.EM_ATENDIMENTO && situacao != SituacaoConsulta.CONCLUIDA) {
            throw new RegraNegocioException("Observações só podem ser registradas em consultas em atendimento ou concluídas.");
        }
        this.observacoes = texto;
    }

    /**
     * Cria o novo agendamento da remarcacao, com a mesma modalidade, paciente e medico.
     * A consulta atual nao e alterada aqui: so depois que a nova for validada e salva
     * e que o service chama {@link #confirmarRemarcacao(Consulta)}.
     */
    public Consulta remarcar(LocalDate novaData, LocalTime novaHora) {
        if (remarcadaParaId != null) {
            throw new RegraNegocioException("Esta consulta já foi remarcada (nova consulta " + remarcadaParaId + ").");
        }
        if (!situacao.podeSerRemarcada()) {
            throw new RegraNegocioException("Uma consulta '" + situacao.getDescricao() + "' não pode ser remarcada.");
        }
        Consulta nova = criarNovoAgendamento(novaData, novaHora);
        nova.consultaOrigemId = getId();
        return nova;
    }

    /** Liga a consulta original a nova e cancela a original se ela ainda estava ativa. */
    public void confirmarRemarcacao(Consulta nova) {
        this.remarcadaParaId = nova.getId();
        if (situacao.estaAtiva()) {
            situacao = SituacaoConsulta.CANCELADA;
        }
    }

    @Override
    protected Duration duracaoPrevista() {
        return DURACAO;
    }

    @Override
    public Profissional profissionalResponsavel() {
        return medico;
    }

    @Override
    public boolean ocupaAgenda() {
        return situacao.estaAtiva();
    }

    @Override
    public String situacaoAtual() {
        return situacao.name();
    }

    @Override
    public boolean foiRealizado() {
        return situacao == SituacaoConsulta.CONCLUIDA;
    }

    /** Cada modalidade sabe criar uma copia de si mesma para outra data e horario. */
    protected abstract Consulta criarNovoAgendamento(LocalDate novaData, LocalTime novaHora);

    public Profissional getMedico() {
        return medico;
    }

    public String getMotivo() {
        return motivo;
    }

    public SituacaoConsulta getSituacao() {
        return situacao;
    }

    public Long getConsultaOrigemId() {
        return consultaOrigemId;
    }

    public Long getRemarcadaParaId() {
        return remarcadaParaId;
    }
}
