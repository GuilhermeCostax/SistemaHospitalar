package br.com.hospital.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.NotNull;

/** Se data nao for enviada, a troca e registrada com a data de hoje. */
public record TrocaQuartoRequest(@NotNull Long quartoId, LocalDate data) {
}
