package com.db.testcontainersdemo.component

import com.db.testcontainersdemo.messaging.OrderCreatedEvent
import org.apache.kafka.clients.consumer.ConsumerConfig
import org.apache.kafka.clients.consumer.KafkaConsumer
import org.apache.kafka.clients.consumer.ConsumerRecords
import org.apache.kafka.common.serialization.StringDeserializer
import org.apache.kafka.common.serialization.ByteArrayDeserializer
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
        return readEvents(Duration.ofSeconds(2)).firstOrNull()
            ?: throw IllegalStateException("No Kafka event was received")
    }

    fun readEvents(timeout: Duration = Duration.ofMillis(300)): List<OrderCreatedEvent> {
        KafkaConsumer<String, OrderCreatedEvent>(consumerProps()).use { consumer ->
            consumer.subscribe(listOf(topic))
            val records = consumer.poll(timeout)
            return records.map { it.value() }
        }
    }

    fun assertNoNewEventsDuring(duration: Duration, pollInterval: Duration = Duration.ofMillis(200)): Boolean {
        KafkaConsumer<String, OrderCreatedEvent>(consumerProps()).use { consumer ->
            consumer.subscribe(listOf(topic))
            consumer.poll(Duration.ofMillis(200))
            consumer.seekToEnd(consumer.assignment())

            val deadline = System.nanoTime() + duration.toNanos()
            while (System.nanoTime() < deadline) {
                val records: ConsumerRecords<String, OrderCreatedEvent> = consumer.poll(pollInterval)
                if (!records.isEmpty) {
                    return false
                }
            }
            return true
        }
    }

    fun readSingleRawEventJson(timeout: Duration = Duration.ofSeconds(2)): String {
        KafkaConsumer<String, ByteArray>(rawConsumerProps()).use { consumer ->
            consumer.subscribe(listOf(topic))
            val records = consumer.poll(timeout)
            val record = records.firstOrNull() ?: throw IllegalStateException("No Kafka event was received")
            return String(record.value(), Charsets.UTF_8)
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

    private fun rawConsumerProps(): Properties {
        return Properties().apply {
            put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers)
            put(ConsumerConfig.GROUP_ID_CONFIG, "component-test-raw-${UUID.randomUUID()}")
            put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest")
            put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer::class.java)
            put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, ByteArrayDeserializer::class.java)
        }
    }
}
