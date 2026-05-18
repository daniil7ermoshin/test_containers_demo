package com.db.testcontainersdemo.api

import com.db.testcontainersdemo.service.ProductNotAvailableException
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.web.client.RestClientException
import org.springframework.web.bind.MethodArgumentNotValidException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import java.time.Instant

@RestControllerAdvice
class GlobalExceptionHandler {
    @ExceptionHandler(ProductNotAvailableException::class)
    fun handleProductNotAvailable(ex: ProductNotAvailableException): ResponseEntity<ErrorResponse> {
        return ResponseEntity.status(HttpStatus.CONFLICT)
            .body(
                ErrorResponse(
                    code = "PRODUCT_NOT_AVAILABLE",
                    message = ex.message ?: "Product is not available",
                    timestamp = Instant.now(),
                ),
            )
    }

    @ExceptionHandler(MethodArgumentNotValidException::class)
    fun handleValidation(ex: MethodArgumentNotValidException): ResponseEntity<ErrorResponse> {
        val message = ex.bindingResult.fieldErrors.firstOrNull()?.defaultMessage ?: "Validation failed"
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
            .body(
                ErrorResponse(
                    code = "VALIDATION_ERROR",
                    message = message,
                    timestamp = Instant.now(),
                ),
            )
    }

    @ExceptionHandler(RestClientException::class)
    fun handleUpstreamError(ex: RestClientException): ResponseEntity<ErrorResponse> {
        return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
            .body(
                ErrorResponse(
                    code = "UPSTREAM_CONTRACT_ERROR",
                    message = "Failed to read product service response",
                    timestamp = Instant.now(),
                ),
            )
    }

    @ExceptionHandler(DataIntegrityViolationException::class)
    fun handleDataIntegrityViolation(ex: DataIntegrityViolationException): ResponseEntity<ErrorResponse> {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
            .body(
                ErrorResponse(
                    code = "INVALID_ORDER",
                    message = "Order payload violates persistence constraints",
                    timestamp = Instant.now(),
                ),
            )
    }
}
