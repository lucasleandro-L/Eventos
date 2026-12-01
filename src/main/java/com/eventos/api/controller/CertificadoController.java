package com.eventos.api.controller;

import com.eventos.api.dto.CertificadoResponse;
import com.eventos.api.dto.ValidacaoCertificadoResponse;
import com.eventos.api.service.CertificadoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Certificados", description = "Emissão de certificados após presença e validação pública por código UUID")
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class CertificadoController {

    private final CertificadoService certificadoService;

    @Operation(summary = "Emitir certificado", description = "Gera certificado para inscrição ativa com presença confirmada. Permitido ao organizador do evento ou ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Certificado emitido"),
            @ApiResponse(responseCode = "400", description = "Participante sem presença confirmada ou evento cancelado"),
            @ApiResponse(responseCode = "409", description = "Certificado já emitido para esta inscrição")
    })
    @PostMapping("/inscricoes/{inscricaoId}/certificado")
    public ResponseEntity<CertificadoResponse> emitir(@PathVariable Long inscricaoId) {
        return ResponseEntity.status(HttpStatus.CREATED).body(certificadoService.emitir(inscricaoId));
    }

    @Operation(summary = "Buscar certificado por ID", description = "Consulta os dados de um certificado emitido (próprio participante ou ADMIN).")
    @GetMapping("/certificados/{id}")
    public ResponseEntity<CertificadoResponse> buscarPorId(@PathVariable Long id) {
        return ResponseEntity.ok(certificadoService.buscarPorId(id));
    }

    @Operation(summary = "Validar autenticidade do certificado", description = "Endpoint público que valida um certificado pelo seu código UUID.")
    @GetMapping("/certificados/validar/{codigo}")
    public ResponseEntity<ValidacaoCertificadoResponse> validar(@PathVariable String codigo) {
        return ResponseEntity.ok(certificadoService.validarPorCodigo(codigo));
    }
}