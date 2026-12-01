package com.eventos.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;
import java.util.List;

@Schema(description = "Contrato padronizado de resposta de erro da API")
public record ErroResponse(
        @Schema(description = "Data e hora em que o erro ocorreu", example = "2026-11-30T22:45:00")
        LocalDateTime timestamp,
        @Schema(description = "Código de status HTTP", example = "403")
        int status,
        @Schema(description = "Categoria resumida do erro", example = "Acesso negado")
        String erro,
        @Schema(description = "Descrição detalhada do motivo do erro", example = "Você só pode consultar suas próprias inscrições.")
        String mensagem,
        @Schema(description = "Endpoint requisitado", example = "/api/v1/usuarios/1/inscricoes")
        String caminho,
        @Schema(description = "Lista de erros por campo (preenchida em validações 422)")
        List<CampoErro> campos
) {
    public static ErroResponse semCampos(int status, String erro, String mensagem, String caminho) {
        return new ErroResponse(LocalDateTime.now(), status, erro, mensagem, caminho, List.of());
    }

    public static ErroResponse comCampos(int status, String erro, String mensagem, String caminho, List<CampoErro> campos) {
        return new ErroResponse(LocalDateTime.now(), status, erro, mensagem, caminho, campos);
    }
}