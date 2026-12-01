package com.eventos.api.controller;

import com.eventos.api.dto.EventoRequest;
import com.eventos.api.dto.EventoResponse;
import com.eventos.api.model.StatusEvento;
import com.eventos.api.service.EventoService;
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

@Tag(name = "Eventos", description = "Criação, consulta, edição, cancelamento e exclusão de eventos")
@RestController
@RequestMapping("/api/v1/eventos")
@RequiredArgsConstructor
public class EventoController {

    private final EventoService eventoService;

    @Operation(summary = "Criar evento", description = "Cria um novo evento ativo. Exige perfil ORGANIZADOR (para si mesmo) ou ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Evento criado com sucesso"),
            @ApiResponse(responseCode = "400", description = "Data passada ou organizador inativo"),
            @ApiResponse(responseCode = "401", description = "Não autenticado"),
            @ApiResponse(responseCode = "403", description = "Perfil sem permissão ou organizador diferente do token"),
            @ApiResponse(responseCode = "422", description = "Campos obrigatórios inválidos")
    })
    @PostMapping
    public ResponseEntity<EventoResponse> criar(@Valid @RequestBody EventoRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(eventoService.criar(req));
    }

    @Operation(summary = "Listar eventos", description = "Lista eventos com filtros opcionais por status (ATIVO/CANCELADO) e categoriaId.")
    @GetMapping
    public ResponseEntity<List<EventoResponse>> listar(
            @RequestParam(required = false) StatusEvento status,
            @RequestParam(required = false) Long categoriaId) {
        return ResponseEntity.ok(eventoService.listar(status, categoriaId));
    }

    @Operation(summary = "Buscar evento por ID", description = "Retorna os detalhes do evento e a quantidade atual de vagas disponíveis.")
    @GetMapping("/{id}")
    public ResponseEntity<EventoResponse> buscarPorId(@PathVariable Long id) {
        return ResponseEntity.ok(eventoService.buscarPorId(id));
    }

    @Operation(summary = "Atualizar evento", description = "Edita um evento ativo. Permitido apenas ao organizador dono do evento ou ADMIN.")
    @PutMapping("/{id}")
    public ResponseEntity<EventoResponse> atualizar(@PathVariable Long id, @Valid @RequestBody EventoRequest req) {
        return ResponseEntity.ok(eventoService.atualizar(id, req));
    }

    @Operation(summary = "Cancelar evento", description = "Altera o status do evento para CANCELADO. Permitido apenas ao organizador dono ou ADMIN.")
    @PatchMapping("/{id}/cancelar")
    public ResponseEntity<EventoResponse> cancelar(@PathVariable Long id) {
        return ResponseEntity.ok(eventoService.cancelar(id));
    }

    @Operation(summary = "Excluir evento", description = "Exclui fisicamente um evento sem inscrições vinculadas. Exclusivo ADMIN.")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluir(@PathVariable Long id) {
        eventoService.excluir(id);
        return ResponseEntity.noContent().build();
    }
}