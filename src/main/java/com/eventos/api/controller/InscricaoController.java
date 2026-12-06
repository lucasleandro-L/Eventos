package com.eventos.api.controller;

import com.eventos.api.dto.InscricaoRequest;
import com.eventos.api.dto.InscricaoResponse;
import com.eventos.api.dto.PresencaRequest;
import com.eventos.api.service.InscricaoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Inscrições e Presença", description = "Inscrição de participantes, consulta, cancelamento e registro de presença em eventos")
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class InscricaoController {

    private final InscricaoService inscricaoService;

    @Operation(summary = "Inscrever participante em evento", description = "Realiza inscrição ativa. Exige perfil PARTICIPANTE inscrevendo a si mesmo.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Inscrição realizada"),
            @ApiResponse(responseCode = "403", description = "Tentativa de inscrever outro usuário ou perfil não autorizado"),
            @ApiResponse(responseCode = "409", description = "Inscrição duplicada ou evento lotado")
    })
    @PostMapping("/eventos/{eventoId}/inscricoes")
    public ResponseEntity<InscricaoResponse> inscrever(@PathVariable Long eventoId, @Valid @RequestBody InscricaoRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(inscricaoService.criar(eventoId, req));
    }

    @Operation(summary = "Listar inscritos do evento", description = "Retorna os inscritos de um evento. Permitido apenas ao organizador dono ou ADMIN.")
    @GetMapping("/eventos/{eventoId}/inscricoes")
    public ResponseEntity<List<InscricaoResponse>> listarPorEvento(@PathVariable Long eventoId) {
        return ResponseEntity.ok(inscricaoService.listarPorEvento(eventoId));
    }

    @Operation(summary = "Buscar inscrição por ID", description = "Retorna os detalhes de uma inscrição (próprio participante, organizador do evento ou ADMIN).")
    @GetMapping("/inscricoes/{inscricaoId}")
    public ResponseEntity<InscricaoResponse> buscarPorId(@PathVariable Long inscricaoId) {
        return ResponseEntity.ok(inscricaoService.buscarPorId(inscricaoId));
    }

    @Operation(summary = "Cancelar inscrição", description = "Cancela uma inscrição ativa. Permitido ao próprio participante ou ADMIN.")
    @PatchMapping("/inscricoes/{inscricaoId}/cancelar")
    public ResponseEntity<InscricaoResponse> cancelar(@PathVariable Long inscricaoId) {
        return ResponseEntity.ok(inscricaoService.cancelar(inscricaoId));
    }

    @Operation(summary = "Registrar presença", description = "Confirma ou remove a presença do participante. Permitido ao organizador do evento ou ADMIN.")
    @PatchMapping("/inscricoes/{inscricaoId}/presenca")
    public ResponseEntity<InscricaoResponse> registrarPresenca(@PathVariable Long inscricaoId, @Valid @RequestBody PresencaRequest req) {
        return ResponseEntity.ok(inscricaoService.registrarPresenca(inscricaoId, req.presente()));
    }
}