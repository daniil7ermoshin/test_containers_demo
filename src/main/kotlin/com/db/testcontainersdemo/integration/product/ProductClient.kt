package com.db.testcontainersdemo.integration.product

interface ProductClient {
    fun getProduct(productId: String): ProductResponse
}
