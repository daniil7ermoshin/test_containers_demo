package com.db.testcontainersdemo.api

import com.db.testcontainersdemo.domain.OrderStatus
import jakarta.validation.constraints.Min
import jakarta.validation.constraints.NotBlank
import java.time.Instant

data class CreateOrderRequest(
    @field:NotBlank
    val productId: String,
    @field:Min(1)
    val quantity: Int,
)

data class OrderResponse(
    val id: Long,
    val status: OrderStatus,
)

data class ErrorResponse(
    val code: String,
    val message: String,
    val timestamp: Instant,
)
