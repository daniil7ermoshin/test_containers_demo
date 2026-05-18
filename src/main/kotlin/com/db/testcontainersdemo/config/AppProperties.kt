package com.db.testcontainersdemo.config

import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties(prefix = "external.product-service")
data class ProductServiceProperties(
    val baseUrl: String,
)

@ConfigurationProperties(prefix = "app.kafka.topics")
data class KafkaTopicsProperties(
    val orderCreated: String,
)
