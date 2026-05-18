package com.db.testcontainersdemo

import com.db.testcontainersdemo.config.KafkaTopicsProperties
import com.db.testcontainersdemo.config.ProductServiceProperties
import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.boot.runApplication

@SpringBootApplication
@EnableConfigurationProperties(
    value = [
        ProductServiceProperties::class,
        KafkaTopicsProperties::class,
    ],
)
class TestcontainersdemoApplication

fun main(args: Array<String>) {
	runApplication<TestcontainersdemoApplication>(*args)
}
