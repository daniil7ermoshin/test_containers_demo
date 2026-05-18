package com.db.testcontainersdemo.service

import com.db.testcontainersdemo.api.CreateOrderRequest
import com.db.testcontainersdemo.config.KafkaTopicsProperties
import com.db.testcontainersdemo.domain.OrderStatus
import com.db.testcontainersdemo.integration.product.ProductClient
import com.db.testcontainersdemo.integration.product.ProductResponse
import com.db.testcontainersdemo.messaging.OrderCreatedEvent
import com.db.testcontainersdemo.persistence.OrderEntity
import com.db.testcontainersdemo.persistence.OrderRepository
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.mockito.ArgumentMatchers.any
import org.mockito.ArgumentMatchers.eq
import org.mockito.Mock
import org.mockito.Mockito.never
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import org.mockito.junit.jupiter.MockitoExtension
import org.springframework.kafka.core.KafkaTemplate
import java.time.Clock

@ExtendWith(MockitoExtension::class)
class OrderServiceUnitTest {
    @Mock
    lateinit var productClient: ProductClient

    @Mock
    lateinit var orderRepository: OrderRepository

    @Mock
    lateinit var kafkaTemplate: KafkaTemplate<String, OrderCreatedEvent>

    private lateinit var orderService: OrderService

    @BeforeEach
    fun setUp() {
        orderService = OrderService(
            productClient = productClient,
            orderRepository = orderRepository,
            kafkaTemplate = kafkaTemplate,
            topics = KafkaTopicsProperties(orderCreated = "orders.created"),
            clock = Clock.systemUTC(),
        )
    }

    @Test
    fun `should create order`() {
        `when`(productClient.getProduct("product-1")).thenReturn(
            ProductResponse(productId = "product-1", isAvailable = true),
        )
        `when`(orderRepository.save(any(OrderEntity::class.java))).thenReturn(
            OrderEntity(id = 1L, productId = "product-1", quantity = 2, status = OrderStatus.CREATED),
        )

        val response = orderService.createOrder(CreateOrderRequest(productId = "product-1", quantity = 2))

        assertEquals(1L, response.id)
        assertEquals(OrderStatus.CREATED, response.status)

        verify(productClient).getProduct("product-1")
        verify(orderRepository).save(any(OrderEntity::class.java))
        verify(kafkaTemplate).send(eq("orders.created"), eq("1"), any())
    }

    @Test
    fun `should throw when product is not available`() {
        `when`(productClient.getProduct("product-1")).thenReturn(
            ProductResponse(productId = "product-1", isAvailable = false),
        )

        assertThrows(ProductNotAvailableException::class.java) {
            orderService.createOrder(CreateOrderRequest(productId = "product-1", quantity = 2))
        }

        verify(orderRepository, never()).save(any())
        verify(kafkaTemplate, never()).send(any<String>(), any<String>(), any())
    }
}
