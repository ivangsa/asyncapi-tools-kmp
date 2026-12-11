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

import io.example.api.model.*;

@Component("customer-commands-channel")
@jakarta.annotation.Generated(value = "asyncapi-generator:spring-kafka")
public class CustomerCommandsChannelConsumer {

    protected Logger log = LoggerFactory.getLogger(getClass());

    protected ICustomerCommandsChannelConsumerService service;
    protected KafkaTemplate<String, Object> kafkaTemplate;

    @Value("#{${app.kafka.topics.customer-commands-channel.dead-letter-queue-error-map:{:}}}")
    protected Map<Class<? extends Exception>, String> errorQueueMap;

    public CustomerCommandsChannelConsumer(ICustomerCommandsChannelConsumerService service, @Autowired(required=false) KafkaTemplate<String, Object> kafkaTemplate) {
        this.service = service;
        this.kafkaTemplate = kafkaTemplate;
    }

    public void setErrorQueueMap(Map<Class<? extends Exception>, String> errorQueueMap) {
        this.errorQueueMap = errorQueueMap;
    }


    @KafkaListener(
            topics = "${app.kafka.topics.customer-commands-channel.topic}",
            autoStartup = "${app.kafka.topics.customer-commands-channel.enabled:true}",
            groupId = "${app.kafka.topics.customer-commands-channel.groupId:}",
            containerFactory = "${app.kafka.topics.customer-commands-channel.containerFactory:}")
    public void listen(@Payload ConsumerRecord payload,
                      org.springframework.messaging.MessageHeaders headers,
                      Acknowledgment acknowledgment) {
        log.debug("Received message: {}", payload);
        try {
            Object unwrappedPayload = payload.value();
            if(unwrappedPayload instanceof CustomerInput) {
                var serviceHeaders = new ICustomerCommandsChannelConsumerService.CustomerInputHeaders();
                serviceHeaders.putAll(headers);
                service.createCustomer((CustomerInput) unwrappedPayload, serviceHeaders);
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
