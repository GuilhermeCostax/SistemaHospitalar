package br.com.hospital.model;

import java.time.LocalDate;

import br.com.hospital.exception.RegraNegocioException;
import jakarta.persistence.Embeddable;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;

/**
 * Periodo em que o paciente de uma internacao ficou em um quarto.
 * A internacao guarda uma passagem para cada quarto utilizado; a passagem
 * atual fica sem data de saida ate a troca de quarto ou a alta.
 * No banco, as passagens ficam na tabela internacao_passagem.
 */
@Embeddable
public class PassagemQuarto {

    @ManyToOne(optional = false)
    @JoinColumn(name = "quarto_id")
    private Quarto quarto;
    private LocalDate dataEntrada;
    private LocalDate dataSaida;

    protected PassagemQuarto() {
    }

    public PassagemQuarto(Quarto quarto, LocalDate dataEntrada) {
        this.quarto = quarto;
        this.dataEntrada = dataEntrada;
    }

    void encerrar(LocalDate data) {
        if (dataSaida != null) {
            throw new RegraNegocioException("A passagem pelo quarto " + quarto.getNumero() + " já foi encerrada.");
        }
        if (data.isBefore(dataEntrada)) {
            throw new RegraNegocioException("A data de saída do quarto " + quarto.getNumero()
                    + " não pode ser anterior à entrada nele (" + dataEntrada + ").");
        }
        this.dataSaida = data;
    }

    public boolean isAtual() {
        return dataSaida == null;
    }

    public Quarto getQuarto() {
        return quarto;
    }

    public LocalDate getDataEntrada() {
        return dataEntrada;
    }

    public LocalDate getDataSaida() {
        return dataSaida;
    }
}
