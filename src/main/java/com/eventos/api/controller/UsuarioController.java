package com.eventos.api.controller;

import com.eventos.api.dto.CertificadoResponse;
import com.eventos.api.dto.InscricaoResponse;
import com.eventos.api.dto.UsuarioRequest;
import com.eventos.api.dto.UsuarioResponse;
import com.eventos.api.service.CertificadoService;
import com.eventos.api.service.InscricaoService;
import com.eventos.api.service.UsuarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Usuários", description = "Administração de usuários (ADMIN) e consulta de inscrições/certificados do próprio usuário")
@RestController
@RequestMapping("/api/v1/usuarios")
@RequiredArgsConstructor
public class UsuarioController {

    private final UsuarioService usuarioService;
    private final InscricaoService inscricaoService;
    private final CertificadoService certificadoService;

    @Operation(summary = "Criar usuário (Admin)", description = "Cadastra usuário com qualquer perfil (ADMIN, ORGANIZADOR, PARTICIPANTE). Exclusivo ADMIN.")
    @PostMapping
    public ResponseEntity<UsuarioResponse> criar(@Valid @RequestBody UsuarioRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(usuarioService.criar(req));
    }

    @Operation(summary = "Listar usuários", description = "Lista todos os usuários do sistema. Exclusivo ADMIN.")
    @GetMapping
    public ResponseEntity<List<UsuarioResponse>> listar() {
        return ResponseEntity.ok(usuarioService.listar());
    }

    @Operation(summary = "Buscar usuário por ID", description = "Consulta dados de um usuário específico. Exclusivo ADMIN.")
    @GetMapping("/{id}")
    public ResponseEntity<UsuarioResponse> buscarPorId(@PathVariable Long id) {
        return ResponseEntity.ok(usuarioService.buscarPorId(id));
    }

    @Operation(summary = "Atualizar usuário", description = "Atualiza dados e perfil de um usuário. Exclusivo ADMIN.")
    @PutMapping("/{id}")
    public ResponseEntity<UsuarioResponse> atualizar(@PathVariable Long id, @Valid @RequestBody UsuarioRequest req) {
        return ResponseEntity.ok(usuarioService.atualizar(id, req));
    }

    @Operation(summary = "Desativar usuário", description = "Realiza desativação lógica (ativo = false) do usuário. Exclusivo ADMIN.")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> desativar(@PathVariable Long id) {
        usuarioService.inativar(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Listar inscrições do usuário", description = "Retorna as inscrições do usuário. Permitido apenas ao próprio usuário ou ADMIN.")
    @GetMapping("/{id}/inscricoes")
    public ResponseEntity<List<InscricaoResponse>> listarInscricoes(@PathVariable Long id) {
        return ResponseEntity.ok(inscricaoService.listarPorUsuario(id));
    }

    @Operation(summary = "Listar certificados do usuário", description = "Retorna os certificados emitidos para o usuário. Permitido apenas ao próprio usuário ou ADMIN.")
    @GetMapping("/{id}/certificados")
    public ResponseEntity<List<CertificadoResponse>> listarCertificados(@PathVariable Long id) {
        return ResponseEntity.ok(certificadoService.listarPorUsuario(id));
    }
}