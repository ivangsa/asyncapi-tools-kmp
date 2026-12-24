package io.example.api.producer;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import org.apache.kafka.clients.producer.ProducerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.context.ApplicationContext;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageHeaders;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.stereotype.Component;

import io.example.billing.avro.OrderPaid;
import io.example.orders.avro.OrderPlaced;

/**
 * 
 */
@Component("DefaultServiceEventsProducerImpl")
@jakarta.annotation.Generated(value = "asyncapi-generator:spring")
public class DefaultServiceEventsProducerImpl implements DefaultServiceEventsProducer {

    protected Logger log = LoggerFactory.getLogger(getClass());

    protected final KafkaTemplate kafkaTemplate;
    protected final ApplicationContext applicationContext;
    @Value("${app.kafka.topics.orders.topic:orders}")
    public String ordersTopicName;
    @Value("${app.kafka.topics.orders.timeout:10}")
    public int ordersTimeout = 10;

    public DefaultServiceEventsProducerImpl(KafkaTemplate kafkaTemplate, ApplicationContext applicationContext) {
        this.kafkaTemplate = kafkaTemplate;
        this.applicationContext = applicationContext;
    }

    /**
     * 
     */
    public boolean publishOrder(OrderPlaced payload, OrderPlacedHeaders headers) {
        log.debug("Sending message to topic: {}", ordersTopicName);
        var _headers = new OrderPlacedHeaders();
        if (headers != null) {
            _headers.putAll(headers);
        }
        _headers.remove("kafka_messageKey", null);
        Message message = MessageBuilder.createMessage(wrapNullPayload(payload), new MessageHeaders(_headers));
        return sendMessage(ordersTopicName, message, ordersTimeout);
    }

    /**
     * 
     */
    public boolean publishOrder(OrderPaid payload, OrderPaidHeaders headers) {
        log.debug("Sending message to topic: {}", ordersTopicName);
        var _headers = new OrderPaidHeaders();
        if (headers != null) {
            _headers.putAll(headers);
        }
        _headers.remove("kafka_messageKey", null);
        Message message = MessageBuilder.createMessage(wrapNullPayload(payload), new MessageHeaders(_headers));
        return sendMessage(ordersTopicName, message, ordersTimeout);
    }

    private boolean sendMessage(String topicName, Message message, int timeout) {
        try {
            var record = kafkaTemplate.getMessageConverter().fromMessage(message, topicName);
            kafkaTemplate.send(record).get(timeout, TimeUnit.SECONDS);
            return true;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt(); // Restore interrupted status
            log.error("Message sending interrupted for topic: {}", topicName, e);
            return false;
        } catch (TimeoutException | ExecutionException e) {
            Throwable cause = (e instanceof ExecutionException) ? e.getCause() : e;
            log.error("Failed to send message to topic {}: {}", topicName, cause.getMessage(), cause);
            throw new RuntimeException("Failed to send message to topic: " + topicName, cause);
        }
    }

    protected Object wrapNullPayload(Object payload) {
        if (payload != null) {
            return payload;
        }
        try {
            return Class.forName("org.springframework.kafka.support.KafkaNull").getField("INSTANCE").get(null);
        } catch (ClassNotFoundException | NoSuchFieldException | IllegalAccessException e) {
            log.warn("Unable to find KafkaNull class, returning null");
            return null;
        }
    }
}
