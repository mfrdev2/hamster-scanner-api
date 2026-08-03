package com.kiosk.hamster.exception;

import com.kiosk.hamster.dto.ApiResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.stream.Collectors;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(HamsterScannerException.class)
    public ResponseEntity<ApiResponse<Void>> handleHamsterScannerException(HamsterScannerException ex) {
        log.error("HamsterScannerException: [code={}] {}", ex.getErrorCode(), ex.getMessage());
        return ResponseEntity
                .status(ex.getHttpStatus())
                .body(ApiResponse.error(ex.getErrorCode(), ex.getMessage()));
    }

    @ExceptionHandler(UnsatisfiedLinkError.class)
    public ResponseEntity<ApiResponse<Void>> handleUnsatisfiedLinkError(UnsatisfiedLinkError ex) {
        log.error("UnsatisfiedLinkError: Native Nitgen NBioBSP/NBioBSPJNI DLL could not be loaded: {}", ex.getMessage(), ex);
        String msg = "Native Nitgen library error: " + ex.getMessage() + ". Please ensure NBioBSP.dll and NBioBSPJNI.dll are available in 32-bit/64-bit matching the JVM.";
        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ApiResponse.error(500, msg));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Void>> handleValidationException(MethodArgumentNotValidException ex) {
        String errors = ex.getBindingResult().getFieldErrors().stream()
                .map(FieldError::getDefaultMessage)
                .collect(Collectors.joining(", "));
        log.warn("Validation error: {}", errors);
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(ApiResponse.error(400, "Validation failed: " + errors));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleGenericException(Exception ex) {
        log.error("Unhandled Exception in Hamster Scanner Service: {}", ex.getMessage(), ex);
        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ApiResponse.error(500, "Unexpected internal error: " + ex.getMessage()));
    }
}
