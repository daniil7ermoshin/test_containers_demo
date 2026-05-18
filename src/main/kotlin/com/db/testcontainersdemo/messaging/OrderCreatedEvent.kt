package com.db.testcontainersdemo.messaging

import java.time.Instant

data class OrderCreatedEvent(
    val orderId: Long,
    val productId: String,
    val quantity: Int,
    val createdAt: Instant,
)
