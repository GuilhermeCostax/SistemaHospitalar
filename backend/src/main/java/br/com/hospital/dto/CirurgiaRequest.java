package br.com.hospital.dto;

import java.time.LocalDate;
import java.time.LocalTime;

import br.com.hospital.enums.TipoCirurgia;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record CirurgiaRequest(
        @NotNull Long pacienteId,
        @NotNull Long cirurgiaoId,
        @NotNull Long salaId,
        @NotNull LocalDate dataPrevista,
        @NotNull LocalTime horaPrevista,
        @NotNull @Positive Integer duracaoMinutos,
        @NotBlank String descricao,
        @NotNull TipoCirurgia tipo,
        String observacoesPreOperatorias) {
}
