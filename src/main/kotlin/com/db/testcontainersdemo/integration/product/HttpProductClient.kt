package com.db.testcontainersdemo.integration.product

import org.springframework.stereotype.Component
import org.springframework.web.client.RestClient

@Component
class HttpProductClient(
    private val productRestClient: RestClient,
) : ProductClient {
    override fun getProduct(productId: String): ProductResponse {
        return productRestClient.get()
            .uri("/products/{id}", productId)
            .retrieve()
            .body(ProductResponse::class.java)
            ?: throw IllegalStateException("Product response is empty")
    }
}
