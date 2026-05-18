package com.db.testcontainersdemo.component

import com.db.testcontainersdemo.api.CreateOrderRequest
import com.db.testcontainersdemo.api.ErrorResponse
import com.db.testcontainersdemo.api.OrderResponse
import com.db.testcontainersdemo.domain.OrderStatus
import com.db.testcontainersdemo.persistence.OrderEntity
import com.db.testcontainersdemo.persistence.OrderRepository
import com.github.tomakehurst.wiremock.client.WireMock.get
import com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor
import com.github.tomakehurst.wiremock.client.WireMock.okJson
import com.github.tomakehurst.wiremock.client.WireMock.stubFor
import com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo
import com.github.tomakehurst.wiremock.client.WireMock.verify
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.awaitility.Awaitility.await
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.HttpEntity
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.dao.DataIntegrityViolationException
import java.time.Duration
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class OrderComponentTest : ComponentTestBase() {
    @Autowired
    lateinit var orderRepository: OrderRepository

    @Autowired
    lateinit var kafkaTestConsumer: KafkaTestConsumer

    @BeforeEach
    fun setUp() {
        orderRepository.deleteAll()
        wireMockServer.resetAll()
    }

    @Test
    fun `should create order save it to database and publish kafka event`() {
        stubFor(
            get(urlEqualTo("/products/product-1"))
                .willReturn(
                    okJson(
                        """
                        {
                          "product_id": "product-1",
                          "is_available": true
                        }
                        """.trimIndent(),
                    ),
                ),
        )

        val response = restTemplate.postForEntity(
            "http://localhost:$port/orders",
            HttpEntity(
                CreateOrderRequest(productId = "product-1", quantity = 2),
                org.springframework.http.HttpHeaders().apply { contentType = MediaType.APPLICATION_JSON },
            ),
            OrderResponse::class.java,
        )

        assertEquals(HttpStatus.CREATED, response.statusCode)

        val order = orderRepository.findAll().single()
        assertEquals("product-1", order.productId)
        assertEquals(2, order.quantity)

        var event = kafkaTestConsumer.readSingleEvent()
        await().atMost(Duration.ofSeconds(3)).untilAsserted {
            event = kafkaTestConsumer.readEvents(Duration.ofMillis(500))
                .firstOrNull { it.orderId == order.id }
                ?: event
            assertEquals(order.id, event.orderId)
        }

        assertEquals(order.id, event.orderId)
        assertEquals("product-1", event.productId)
        assertEquals(2, event.quantity)

        verify(getRequestedFor(urlEqualTo("/products/product-1")))
    }

    @Test
    fun `should not create order when product is not available`() {
        stubFor(
            get(urlEqualTo("/products/product-1"))
                .willReturn(
                    okJson(
                        """
                        {
                          "product_id": "product-1",
                          "is_available": false
                        }
                        """.trimIndent(),
                    ),
                ),
        )

        val response = restTemplate.postForEntity(
            "http://localhost:$port/orders",
            CreateOrderRequest(productId = "product-1", quantity = 2),
            ErrorResponse::class.java,
        )

        assertEquals(HttpStatus.CONFLICT, response.statusCode)
        assertTrue(orderRepository.findAll().isEmpty())

        assertTrue(kafkaTestConsumer.assertNoNewEventsDuring(Duration.ofSeconds(10)))
    }

    @Test
    fun `should return bad gateway when product service returns camel case payload`() {
        stubFor(
            get(urlEqualTo("/products/product-1"))
                .willReturn(
                    okJson(
                        """
                        {
                          "productId": "product-1",
                          "isAvailable": true
                        }
                        """.trimIndent(),
                    ),
                ),
        )

        val response = restTemplate.postForEntity(
            "http://localhost:$port/orders",
            CreateOrderRequest(productId = "product-1", quantity = 2),
            ErrorResponse::class.java,
        )

        assertEquals(HttpStatus.BAD_GATEWAY, response.statusCode)
        assertTrue(orderRepository.findAll().isEmpty())
        assertTrue(kafkaTestConsumer.assertNoNewEventsDuring(Duration.ofSeconds(2)))
        verify(getRequestedFor(urlEqualTo("/products/product-1")))
    }

    @Test
    fun `should reject negative quantity on persistence and keep side effects empty`() {
        stubFor(
            get(urlEqualTo("/products/product-1"))
                .willReturn(
                    okJson(
                        """
                        {
                          "product_id": "product-1",
                          "is_available": true
                        }
                        """.trimIndent(),
                    ),
                ),
        )

        val response = restTemplate.postForEntity(
            "http://localhost:$port/orders",
            CreateOrderRequest(productId = "product-1", quantity = -1),
            ErrorResponse::class.java,
        )

        assertEquals(HttpStatus.BAD_REQUEST, response.statusCode)
        assertEquals("INVALID_ORDER", response.body?.code)
        assertTrue(orderRepository.findAll().isEmpty())
        assertTrue(kafkaTestConsumer.assertNoNewEventsDuring(Duration.ofSeconds(2)))
        verify(getRequestedFor(urlEqualTo("/products/product-1")))
    }

    @Test
    fun `should publish event in expected json format`() {
        stubFor(
            get(urlEqualTo("/products/product-1"))
                .willReturn(
                    okJson(
                        """
                        {
                          "product_id": "product-1",
                          "is_available": true
                        }
                        """.trimIndent(),
                    ),
                ),
        )

        val response = restTemplate.postForEntity(
            "http://localhost:$port/orders",
            CreateOrderRequest(productId = "product-1", quantity = 2),
            OrderResponse::class.java,
        )

        assertEquals(HttpStatus.CREATED, response.statusCode)

        val rawJson = kafkaTestConsumer.readSingleRawEventJson()
        assertEquals(
            """{"orderId":${response.body!!.id},"productId":"product-1","quantity":2,"createdAt":1767225600.000000000}""",
            rawJson,
        )
    }
}
