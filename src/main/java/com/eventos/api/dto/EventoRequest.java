package com.eventos.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.time.LocalDate;

@Schema(description = "Dados de entrada para criação ou atualização de um evento")
public record EventoRequest(
        @Schema(description = "Título do evento", example = "Semana de Tecnologia 2026")
        @NotBlank(message = "Título é obrigatório")
        String titulo,

        @Schema(description = "Descrição detalhada do evento", example = "Palestras e workshops sobre desenvolvimento backend")
        String descricao,

        @Schema(description = "Data de realização (não pode ser anterior à data atual)", example = "2026-12-15")
        @NotNull(message = "Data do evento é obrigatória")
        LocalDate dataEvento,

        @Schema(description = "Local físico ou link de transmissão", example = "Auditório Central")
        String local,

        @Schema(description = "Carga horária total em horas", example = "8")
        @NotNull(message = "Carga horária é obrigatória")
        @Positive(message = "Carga horária deve ser maior que zero")
        Integer cargaHoraria,

        @Schema(description = "Lotação máxima de participantes", example = "100")
        @NotNull(message = "Capacidade é obrigatória")
        @Positive(message = "Capacidade deve ser maior que zero")
        Integer capacidade,

        @Schema(description = "ID de uma categoria previamente cadastrada", example = "1")
        @NotNull(message = "Categoria é obrigatória")
        Long categoriaId,

        @Schema(description = "ID do usuário responsável pela organização", example = "2")
        @NotNull(message = "Organizador é obrigatório")
        Long organizadorId
) {}