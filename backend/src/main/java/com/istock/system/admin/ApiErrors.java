package com.istock.system.admin;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

@RestControllerAdvice
public class ApiErrors {
    @ExceptionHandler(OptimisticLockingFailureException.class)
    public ResponseEntity<?> staleUpdate() {
        return ResponseEntity.status(409).body(Map.of("message",
                "O estoque foi alterado por outra operação. Atualize os dados e tente novamente."));
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<?> status(ResponseStatusException exception) {
        String message = exception.getReason() == null
                ? "Não foi possível concluir a operação."
                : exception.getReason();
        return ResponseEntity.status(exception.getStatusCode()).body(Map.of("message", message));
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<?> conflict() {
        return ResponseEntity.status(409).body(Map.of("message",
                "O cadastro está duplicado ou vinculado a movimentações. Verifique os dados ou desative o usuário."));
    }
}
