package com.db.testcontainersdemo.service

import com.db.testcontainersdemo.api.CreateOrderRequest
import com.db.testcontainersdemo.api.OrderResponse
import com.db.testcontainersdemo.config.KafkaTopicsProperties
import com.db.testcontainersdemo.domain.OrderStatus
import com.db.testcontainersdemo.integration.product.ProductClient
import com.db.testcontainersdemo.messaging.OrderCreatedEvent
import com.db.testcontainersdemo.persistence.OrderEntity
import com.db.testcontainersdemo.persistence.OrderRepository
import org.springframework.kafka.core.KafkaTemplate
import org.springframework.stereotype.Service
import java.time.Clock
import java.time.Instant

@Service
class OrderService(
    private val productClient: ProductClient,
    private val orderRepository: OrderRepository,
    private val kafkaTemplate: KafkaTemplate<String, OrderCreatedEvent>,
    private val topics: KafkaTopicsProperties,
    private val clock: Clock,
) {
    fun createOrder(request: CreateOrderRequest): OrderResponse {
        val product = productClient.getProduct(request.productId)

        if (!product.isAvailable) {
            throw ProductNotAvailableException(request.productId)
        }

        val order = orderRepository.save(
            OrderEntity(
                productId = request.productId,
                quantity = request.quantity,
                status = OrderStatus.CREATED,
            ),
        )

        kafkaTemplate.send(
            topics.orderCreated,
            order.id.toString(),
            OrderCreatedEvent(
                orderId = order.id!!,
                productId = order.productId,
                quantity = order.quantity,
                createdAt = Instant.now(clock),
            ),
        )

        return OrderResponse(
            id = order.id!!,
            status = order.status,
        )
    }
}
