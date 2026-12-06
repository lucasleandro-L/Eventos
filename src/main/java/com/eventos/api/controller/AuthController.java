package com.eventos.api.controller;

import com.eventos.api.dto.CadastroRequest;
import com.eventos.api.dto.LoginRequest;
import com.eventos.api.dto.LoginResponse;
import com.eventos.api.dto.UsuarioResponse;
import com.eventos.api.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Autenticação", description = "Login, auto-cadastro de participantes e consulta do usuário autenticado")
@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService service;

    @Operation(summary = "Autenticar usuário", description = "Valida e-mail e senha e retorna o token JWT Bearer.")
    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest req) {
        return service.login(req);
    }

    @Operation(summary = "Cadastrar participante", description = "Cria uma nova conta pública com perfil PARTICIPANTE.")
    @PostMapping("/cadastro")
    @ResponseStatus(HttpStatus.CREATED)
    public UsuarioResponse cadastro(@Valid @RequestBody CadastroRequest req) {
        return service.cadastrar(req);
    }

    @Operation(summary = "Consultar usuário autenticado", description = "Retorna os dados do usuário dono do token JWT informado.")
    @GetMapping("/eu")
    public UsuarioResponse eu(Authentication authentication) {
        return service.buscarPorEmail(authentication.getName());
    }
}