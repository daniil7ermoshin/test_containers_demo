package com.db.testcontainersdemo.integration.product

import com.fasterxml.jackson.annotation.JsonProperty

data class ProductResponse(
    @JsonProperty("product_id")
    val productId: String,
    @JsonProperty("is_available")
    val isAvailable: Boolean,
)
