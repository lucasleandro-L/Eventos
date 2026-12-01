package com.eventos.api.exception;

import com.eventos.api.dto.CampoErro;
import com.eventos.api.dto.ErroResponse;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.List;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(RecursoNaoEncontradoException.class)
    public ResponseEntity<ErroResponse> tratarNaoEncontrado(RecursoNaoEncontradoException ex, HttpServletRequest req) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(
                ErroResponse.semCampos(404, "Não encontrado", ex.getMessage(), req.getRequestURI())
        );
    }

    @ExceptionHandler(RegraDeNegocioException.class)
    public ResponseEntity<ErroResponse> tratarRegraDeNegocio(RegraDeNegocioException ex, HttpServletRequest req) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(
                ErroResponse.semCampos(400, "Erro de regra de negócio", ex.getMessage(), req.getRequestURI())
        );
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    public ResponseEntity<ErroResponse> tratarRequisicaoInvalida(Exception ex, HttpServletRequest req) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(
                ErroResponse.semCampos(400, "Requisição inválida", "Corpo JSON ou parâmetro de URL malformado.", req.getRequestURI())
        );
    }

    @ExceptionHandler(CredenciaisInvalidasException.class)
    public ResponseEntity<ErroResponse> tratarCredenciais(CredenciaisInvalidasException ex, HttpServletRequest req) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(
                ErroResponse.semCampos(401, "Não autenticado", ex.getMessage(), req.getRequestURI())
        );
    }

    @ExceptionHandler({AcessoNegadoException.class, AccessDeniedException.class})
    public ResponseEntity<ErroResponse> tratarAcessoNegado(RuntimeException ex, HttpServletRequest req) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(
                ErroResponse.semCampos(403, "Acesso negado", ex.getMessage(), req.getRequestURI())
        );
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ErroResponse> tratarMetodoNaoSuportado(HttpRequestMethodNotSupportedException ex, HttpServletRequest req) {
        return ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED).body(
                ErroResponse.semCampos(405, "Método não permitido", "O método HTTP " + ex.getMethod() + " não é suportado nesta rota.", req.getRequestURI())
        );
    }

    @ExceptionHandler({ConflitoException.class, DataIntegrityViolationException.class})
    public ResponseEntity<ErroResponse> tratarConflito(Exception ex, HttpServletRequest req) {
        String mensagem = ex instanceof ConflitoException
                ? ex.getMessage()
                : "Violação de integridade de dados. Verifique registros duplicados ou vínculos ativos.";
        return ResponseEntity.status(HttpStatus.CONFLICT).body(
                ErroResponse.semCampos(409, "Conflito", mensagem, req.getRequestURI())
        );
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErroResponse> tratarValidacao(MethodArgumentNotValidException ex, HttpServletRequest req) {
        List<CampoErro> campos = ex.getBindingResult().getFieldErrors().stream()
                .map(this::paraCampoErro)
                .toList();
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY).body(
                ErroResponse.comCampos(422, "Dados inválidos", "Um ou mais campos são inválidos.", req.getRequestURI(), campos)
        );
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErroResponse> tratarErroInterno(Exception ex, HttpServletRequest req) {
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(
                ErroResponse.semCampos(500, "Erro interno do servidor", "Ocorreu um erro inesperado ao processar a requisição.", req.getRequestURI())
        );
    }

    private CampoErro paraCampoErro(FieldError erro) {
        return new CampoErro(erro.getField(), erro.getDefaultMessage());
    }
}