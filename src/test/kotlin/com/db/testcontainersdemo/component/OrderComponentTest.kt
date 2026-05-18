package com.db.testcontainersdemo.component

import com.db.testcontainersdemo.api.CreateOrderRequest
import com.db.testcontainersdemo.api.ErrorResponse
import com.db.testcontainersdemo.api.OrderResponse
import com.db.testcontainersdemo.persistence.OrderRepository
import com.github.tomakehurst.wiremock.client.WireMock.get
import com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor
import com.github.tomakehurst.wiremock.client.WireMock.okJson
import com.github.tomakehurst.wiremock.client.WireMock.stubFor
import com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo
import com.github.tomakehurst.wiremock.client.WireMock.verify
import org.assertj.core.api.Assertions.assertThat
import org.awaitility.Awaitility.await
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.HttpEntity
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import java.time.Duration
import kotlin.test.assertEquals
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

        await().atMost(Duration.ofSeconds(5)).untilAsserted {
            val event = kafkaTestConsumer.readSingleEvent()

            assertEquals(order.id, event.orderId)
            assertEquals("product-1", event.productId)
            assertEquals(2, event.quantity)
        }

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

        await().during(Duration.ofSeconds(1)).untilAsserted {
            assertThat(kafkaTestConsumer.readEvents()).isEmpty()
        }
    }
}
