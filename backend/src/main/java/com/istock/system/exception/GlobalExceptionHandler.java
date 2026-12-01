package com.istock.system.exception;

import com.istock.system.dtos.response.ApiError;
import com.istock.system.dtos.response.FieldError;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {
    @ExceptionHandler(OptimisticLockingFailureException.class)
    public ResponseEntity<?> staleUpdate() {
        return ResponseEntity.status(409).body(Map.of("message",
                "Stock was changed by another operation. Refresh the data and try again."));
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<?> status(ResponseStatusException exception) {
        String message = exception.getReason() == null
                ? "The operation could not be completed."
                : exception.getReason();
        return ResponseEntity.status(exception.getStatusCode()).body(Map.of("message", message));
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<?> conflict() {
        return ResponseEntity.status(409).body(Map.of("message",
                "The record already exists or is linked to stock movements. Check the data or deactivate the user."));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex
    ) {
        Map<String, String> externalNames = Map.of(
                "skuCode", "sku_code",
                "minimumStockLevel", "minimum_stock_level",
                "manufacturerId", "manufacturer_id",
                "currentBalance", "current_balance",
                "isActive", "is_active",
                "customReason", "custom_reason",
                "reasonSelectionValid", "custom_reason",
                "reasonMovementId", "reason_movement_id"
        );
        List<FieldError> fields = ex.getBindingResult().getFieldErrors().stream()
                .map(fieldError -> new FieldError(
                        externalNames.getOrDefault(fieldError.getField(), fieldError.getField()),
                        fieldError.getDefaultMessage()
                ))
                .toList();

        ApiError error = new ApiError(
                HttpStatus.BAD_REQUEST.value(),
                "VALIDATION_ERROR",
                "Request validation failed.",
                fields
        );

        return ResponseEntity.badRequest().body(error);
    }

    @ExceptionHandler(UserAlreadyExist.class)
    public ResponseEntity<ApiError> handleUserAlreadyExist(UserAlreadyExist ex) {
        ApiError error = new ApiError(
                HttpStatus.CONFLICT.value(),
                "USER_ALREADY_EXISTS",
                ex.getMessage()
        );
        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(error);
    }

    @ExceptionHandler(PastilleAlreadyExists.class)
    public ResponseEntity<ApiError> handlePastilleAlreadyExists(PastilleAlreadyExists ex) {
        ApiError error = new ApiError(
                HttpStatus.CONFLICT.value(),
                "PASTILLE_ALREADY_EXISTS",
                ex.getMessage()
        );

        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(error);
    }

    @ExceptionHandler(InsufficientStockException.class)
    public ResponseEntity<ApiError> handleInsufficientStock(InsufficientStockException ex) {
        ApiError error = new ApiError(
                HttpStatus.CONFLICT.value(),
                "INSUFFICIENT_STOCK",
                ex.getMessage()
        );

        return ResponseEntity.status(HttpStatus.CONFLICT).body(error);
    }

    @ExceptionHandler(MovementNotFound.class)
    public ResponseEntity<ApiError> handleMovementNotFound(MovementNotFound ex) {
        ApiError error = new ApiError(
                HttpStatus.NOT_FOUND.value(),
                "MOVEMENT_NOT_FOUND",
                ex.getMessage()
        );

        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
    }

    @ExceptionHandler(InvalidMovementDateRangeException.class)
    public ResponseEntity<ApiError> handleInvalidMovementDateRange(InvalidMovementDateRangeException ex) {
        ApiError error = new ApiError(
                HttpStatus.BAD_REQUEST.value(),
                "INVALID_MOVEMENT_DATE_RANGE",
                ex.getMessage()
        );

        return ResponseEntity.badRequest().body(error);
    }

    @ExceptionHandler(ManufacturerNotFound.class)
    public ResponseEntity<ApiError> handleManufacturerNotFound(ManufacturerNotFound ex) {
        ApiError error = new ApiError(
                HttpStatus.NOT_FOUND.value(),
                "MANUFACTURER_NOT_FOUND",
                ex.getMessage()
        );

        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(error);
    }

    @ExceptionHandler(PastilleNotFound.class)
    public ResponseEntity<ApiError> handlePastilleNotFound(PastilleNotFound ex) {
        ApiError error = new ApiError(
                HttpStatus.NOT_FOUND.value(),
                "PASTILLE_NOT_FOUND",
                ex.getMessage()
        );

        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
    }

    @ExceptionHandler(ReasonMovementNotFound.class)
    public ResponseEntity<ApiError> handleReasonMovementNotFound(ReasonMovementNotFound ex) {
        ApiError error = new ApiError(
                HttpStatus.NOT_FOUND.value(),
                "REASON_MOVEMENT_NOT_FOUND",
                ex.getMessage()
        );

        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
    }

    @ExceptionHandler(PastilleCategoryNotFound.class)
    public ResponseEntity<ApiError> handleCategoryNotFound(PastilleCategoryNotFound ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new ApiError(404, "PASTILLE_CATEGORY_NOT_FOUND", ex.getMessage()));
    }

    @ExceptionHandler(PastilleCategoryAlreadyExists.class)
    public ResponseEntity<ApiError> handleCategoryAlreadyExists(PastilleCategoryAlreadyExists ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new ApiError(409, "PASTILLE_CATEGORY_ALREADY_EXISTS", ex.getMessage()));
    }

    @ExceptionHandler(PastilleCategoryInUse.class)
    public ResponseEntity<ApiError> handleCategoryInUse(PastilleCategoryInUse ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new ApiError(409, "PASTILLE_CATEGORY_IN_USE", ex.getMessage()));
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiError> handleMethodArgumentTypeMismatch(
            MethodArgumentTypeMismatchException ex
    ) {
        String message = "Invalid value for parameter '" + ex.getName() + "'.";

        ApiError error = new ApiError(
                HttpStatus.BAD_REQUEST.value(),
                "INVALID_QUERY_PARAMETER",
                message,
                List.of()
        );

        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(error);
    }
}
