package br.com.hospital.dto;

import jakarta.validation.constraints.NotBlank;

public record SalaCirurgicaRequest(
        @NotBlank String numero,
        String descricao) {
}
