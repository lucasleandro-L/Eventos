package com.eventos.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

@Schema(description = "Credenciais de autenticação para geração do token JWT")
public record LoginRequest(
        @Schema(description = "E-mail cadastrado do usuário", example = "admin@eventos.com")
        @NotBlank(message = "E-mail é obrigatório")
        @Email(message = "E-mail inválido")
        String email,

        @Schema(description = "Senha do usuário", example = "Admin@123")
        @NotBlank(message = "Senha é obrigatória")
        String senha
) {}