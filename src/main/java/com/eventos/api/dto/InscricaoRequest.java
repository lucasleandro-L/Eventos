package com.eventos.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

@Schema(description = "Dados para inscrição de um participante em um evento")
public record InscricaoRequest(
        @Schema(description = "ID do participante que será inscrito (deve coincidir com o usuário autenticado)", example = "3")
        @NotNull(message = "ID do usuário é obrigatório")
        Long usuarioId
) {}