package br.com.hospital.model;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import br.com.hospital.enums.StatusCirurgia;
import br.com.hospital.enums.TipoCirurgia;
import br.com.hospital.exception.RegraNegocioException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "procedimento_cirurgico")
public class ProcedimentoCirurgico extends Atendimento {

    /** Limite de duracao prevista de um procedimento (em minutos): 24 horas. */
    public static final int DURACAO_MAXIMA_MINUTOS = 24 * 60;

    @ManyToOne(optional = false)
    @JoinColumn(name = "cirurgiao_id")
    private Cirurgiao cirurgiao;
    @ManyToOne(optional = false)
    @JoinColumn(name = "sala_id")
    private SalaCirurgica sala;
    // tempo que o procedimento reserva o cirurgiao, o paciente e a sala
    private int duracaoMinutos;
    @Column(length = 1000)
    private String descricao;
    @Enumerated(EnumType.STRING)
    private TipoCirurgia tipo;
    @Column(length = 2000)
    private String observacoesPreOperatorias;
    @Column(length = 2000)
    private String observacoesPosOperatorias;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatusCirurgia status = StatusCirurgia.AGENDADO;
    // data e hora em que realmente aconteceu (a "data" e "hora" da classe base sao as previstas)
    private LocalDate dataEfetiva;
    private LocalTime horaEfetiva;

    protected ProcedimentoCirurgico() {
    }

    public ProcedimentoCirurgico(Paciente paciente, Cirurgiao cirurgiao, SalaCirurgica sala,
                                 LocalDate dataPrevista, LocalTime horaPrevista, int duracaoMinutos,
                                 String descricao, TipoCirurgia tipo, String observacoesPreOperatorias) {
        super(paciente, dataPrevista, horaPrevista);
        this.cirurgiao = cirurgiao;
        this.sala = sala;
        this.duracaoMinutos = duracaoMinutos;
        this.descricao = descricao;
        this.tipo = tipo;
        this.observacoesPreOperatorias = observacoesPreOperatorias;
    }

    @Override
    public void validarCondicoes() {
        validarCamposComuns();
        if (cirurgiao == null) {
            throw new RegraNegocioException("O procedimento precisa de um cirurgião responsável.");
        }
        if (sala == null) {
            throw new RegraNegocioException("O procedimento precisa de uma sala cirúrgica.");
        }
        if (duracaoMinutos <= 0 || duracaoMinutos > DURACAO_MAXIMA_MINUTOS) {
            throw new RegraNegocioException("A duração prevista do procedimento deve ser de 1 a "
                    + DURACAO_MAXIMA_MINUTOS + " minutos.");
        }
        if (descricao == null || descricao.isBlank()) {
            throw new RegraNegocioException("O procedimento precisa de uma descrição.");
        }
        if (tipo == null) {
            throw new RegraNegocioException("Informe o tipo da cirurgia.");
        }
        if (LocalDateTime.of(data, hora).isBefore(LocalDateTime.now())) {
            throw new RegraNegocioException("Não é possível agendar um procedimento no passado.");
        }
    }

    public void iniciar() {
        if (status != StatusCirurgia.AGENDADO) {
            throw new RegraNegocioException("Só é possível iniciar um procedimento agendado.");
        }
        status = StatusCirurgia.EM_ANDAMENTO;
        dataEfetiva = LocalDate.now();
        horaEfetiva = LocalTime.now().withNano(0);
    }

    public void concluir() {
        if (status != StatusCirurgia.EM_ANDAMENTO) {
            throw new RegraNegocioException("Não é possível concluir um procedimento que não foi iniciado.");
        }
        status = StatusCirurgia.CONCLUIDO;
    }

    public void cancelar() {
        if (status != StatusCirurgia.AGENDADO) {
            throw new RegraNegocioException("Só é possível cancelar um procedimento que ainda está agendado.");
        }
        status = StatusCirurgia.CANCELADO;
    }

    public void registrarPosOperatorio(String texto) {
        if (status != StatusCirurgia.EM_ANDAMENTO && status != StatusCirurgia.CONCLUIDO) {
            throw new RegraNegocioException("Observações pós-operatórias só podem ser registradas depois que o procedimento começa.");
        }
        this.observacoesPosOperatorias = texto;
        this.observacoes = texto;
    }

    /** Agendado ou em andamento: ainda ocupa a agenda do cirurgiao. */
    public boolean estaPendente() {
        return status == StatusCirurgia.AGENDADO || status == StatusCirurgia.EM_ANDAMENTO;
    }

    @Override
    public String getModalidade() {
        return "PROCEDIMENTO_CIRURGICO";
    }

    @Override
    protected Duration duracaoPrevista() {
        return Duration.ofMinutes(duracaoMinutos);
    }

    @Override
    public Profissional profissionalResponsavel() {
        return cirurgiao;
    }

    @Override
    public boolean ocupaAgenda() {
        return estaPendente();
    }

    @Override
    public String situacaoAtual() {
        return status.name();
    }

    @Override
    public boolean foiRealizado() {
        return status == StatusCirurgia.CONCLUIDO;
    }

    public Cirurgiao getCirurgiao() {
        return cirurgiao;
    }

    public SalaCirurgica getSala() {
        return sala;
    }

    public int getDuracaoMinutos() {
        return duracaoMinutos;
    }

    public String getDescricao() {
        return descricao;
    }

    public TipoCirurgia getTipo() {
        return tipo;
    }

    public String getObservacoesPreOperatorias() {
        return observacoesPreOperatorias;
    }

    public String getObservacoesPosOperatorias() {
        return observacoesPosOperatorias;
    }

    public StatusCirurgia getStatus() {
        return status;
    }

    public LocalDate getDataEfetiva() {
        return dataEfetiva;
    }

    public LocalTime getHoraEfetiva() {
        return horaEfetiva;
    }
}
