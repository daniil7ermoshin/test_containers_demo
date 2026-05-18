package com.db.testcontainersdemo.config

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.web.client.RestClient

@Configuration
class ProductClientConfig {
    @Bean
    fun productRestClient(properties: ProductServiceProperties): RestClient {
        return RestClient.builder()
            .baseUrl(properties.baseUrl)
            .build()
    }
}
