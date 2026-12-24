package io.example.api.consumer;

import java.util.HashMap;
import java.util.Map;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

import io.example.billing.avro.OrderPaid;
import io.example.orders.avro.OrderPlaced;

@Component("orders")
@jakarta.annotation.Generated(value = "asyncapi-generator:spring")
public class OrdersConsumer {

    protected Logger log = LoggerFactory.getLogger(getClass());

    protected IOrdersConsumerService service;
    protected KafkaTemplate<String, Object> kafkaTemplate;

    @Value("#{${app.kafka.topics.orders.dead-letter-queue-error-map:{:}}}")
    protected Map<Class<? extends Exception>, String> errorQueueMap;

    public OrdersConsumer(IOrdersConsumerService service, @Autowired(required=false) KafkaTemplate<String, Object> kafkaTemplate) {
        this.service = service;
        this.kafkaTemplate = kafkaTemplate;
    }

    public void setErrorQueueMap(Map<Class<? extends Exception>, String> errorQueueMap) {
        this.errorQueueMap = errorQueueMap;
    }

    @KafkaListener(
            topics = "${app.kafka.topics.orders.topic}",
            autoStartup = "${app.kafka.topics.orders.enabled:true}",
            groupId = "${app.kafka.topics.orders.groupId:}",
            containerFactory = "${app.kafka.topics.orders.containerFactory:}")
    public void listen(@Payload ConsumerRecord payload,
                      org.springframework.messaging.MessageHeaders headers,
                      Acknowledgment acknowledgment) {
        log.debug("Received message: {}", payload);
        try {
            Object unwrappedPayload = payload.value();
            if(unwrappedPayload instanceof OrderPlaced) {
                var serviceHeaders = new IOrdersConsumerService.OrderPlacedHeaders();
                serviceHeaders.putAll(headers);
                service.onOrder((OrderPlaced) unwrappedPayload, serviceHeaders);
                acknowledgment.acknowledge();
                return;
            }
            if(unwrappedPayload instanceof OrderPaid) {
                var serviceHeaders = new IOrdersConsumerService.OrderPaidHeaders();
                serviceHeaders.putAll(headers);
                service.onOrder((OrderPaid) unwrappedPayload, serviceHeaders);
                acknowledgment.acknowledge();
                return;
            }
            log.warn("Received message without any business handler: [payload: {}]", unwrappedPayload.getClass().getName());
            service.defaultHandler(unwrappedPayload, headers);
            acknowledgment.acknowledge();
        } catch (Exception e) {
            log.error("Error processing message", e);
            throw e; // Let RetryableTopic handle retries and DLQ
        }
    }
}
