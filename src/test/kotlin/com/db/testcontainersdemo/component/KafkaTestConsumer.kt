package com.db.testcontainersdemo.component

import com.db.testcontainersdemo.messaging.OrderCreatedEvent
import org.apache.kafka.clients.consumer.ConsumerConfig
import org.apache.kafka.clients.consumer.KafkaConsumer
import org.apache.kafka.common.serialization.StringDeserializer
import org.springframework.beans.factory.annotation.Value
import org.springframework.kafka.support.serializer.JsonDeserializer
import org.springframework.stereotype.Component
import java.time.Duration
import java.util.Properties
import java.util.UUID

@Component
class KafkaTestConsumer(
    @Value("\${spring.kafka.bootstrap-servers}") private val bootstrapServers: String,
    @Value("\${app.kafka.topics.order-created}") private val topic: String,
) {
    fun readSingleEvent(): OrderCreatedEvent {
        return readEvents(Duration.ofSeconds(2)).single()
    }

    fun readEvents(timeout: Duration = Duration.ofMillis(300)): List<OrderCreatedEvent> {
        KafkaConsumer<String, OrderCreatedEvent>(consumerProps()).use { consumer ->
            consumer.subscribe(listOf(topic))
            val records = consumer.poll(timeout)
            return records.map { it.value() }
        }
    }

    private fun consumerProps(): Properties {
        return Properties().apply {
            put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers)
            put(ConsumerConfig.GROUP_ID_CONFIG, "component-test-${UUID.randomUUID()}")
            put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest")
            put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer::class.java)
            put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, JsonDeserializer::class.java)
            put(JsonDeserializer.TRUSTED_PACKAGES, "*")
            put(JsonDeserializer.VALUE_DEFAULT_TYPE, OrderCreatedEvent::class.java.name)
        }
    }
}
