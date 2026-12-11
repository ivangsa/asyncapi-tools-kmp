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
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageHeaders;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.stereotype.Component;

import io.example.api.model.*;

@Component("app-customer-events-channel")
@jakarta.annotation.Generated(value = "asyncapi-generator:spring-kafka")@org.springframework.aot.generate.Generated
public class CustomerEventsChannelListener {

    protected Logger log = LoggerFactory.getLogger(getClass());

    protected ICustomerEventsChannelConsumerService service;
    protected KafkaTemplate<String, Object> kafkaTemplate;

    @Value("#{${app.kafka.topics.app-customer-events-channel.dead-letter-queue-error-map:{:}}}")
    protected Map<Class<? extends Exception>, String> errorQueueMap;
    public EnvelopeUnWrapper envelopeUnWrapper;

    public CustomerEventsChannelListener(ICustomerEventsChannelConsumerService service, @Autowired(required=false) KafkaTemplate<String, Object> kafkaTemplate) {
        this.service = service;
        this.kafkaTemplate = kafkaTemplate;
    }

    public void setErrorQueueMap(Map<Class<? extends Exception>, String> errorQueueMap) {
        this.errorQueueMap = errorQueueMap;
    }
    @Autowired(required = false)
    public void setEnvelopeUnWrapper(EnvelopeUnWrapper envelopeUnWrapper) {
        this.envelopeUnWrapper = envelopeUnWrapper;
    }


    @KafkaListener(
            topics = "${app.kafka.topics.app-customer-events-channel.topic}",
            autoStartup = "${app.kafka.topics.app-customer-events-channel.enabled:true}",
            groupId = "${app.kafka.topics.app-customer-events-channel.groupId:}",
            containerFactory = "${app.kafka.topics.app-customer-events-channel.containerFactory:}")
    public void listen(@Payload ConsumerRecord payload,
                      org.springframework.messaging.MessageHeaders headers,
                      Acknowledgment acknowledgment) {
        log.debug("Received message: {}", payload);
        try {
            Object unwrappedPayload = payload.value();
            if(unwrappedPayload instanceof CustomerDeleted) {
                service.onCreateCustomerCustomerEvent$CustomerDeleted(MessageBuilder.createMessage((CustomerDeleted) unwrappedPayload, new MessageHeaders(headers)));
                acknowledgment.acknowledge();
                return;
            }
            if(unwrappedPayload instanceof CustomerEvent) {
                service.onCreateCustomerCustomerEvent$CustomerEvent(MessageBuilder.createMessage((CustomerEvent) unwrappedPayload, new MessageHeaders(headers)));
                acknowledgment.acknowledge();
                return;
            }
            if(unwrappedPayload instanceof CustomerUpdated) {
                service.onCreateCustomerCustomerEvent$CustomerUpdated(MessageBuilder.createMessage((CustomerUpdated) unwrappedPayload, new MessageHeaders(headers)));
                acknowledgment.acknowledge();
                return;
            }
            if(unwrappedPayload instanceof CustomerCreated) {
                service.onCreateCustomerCustomerEvent$CustomerCreated(MessageBuilder.createMessage((CustomerCreated) unwrappedPayload, new MessageHeaders(headers)));
                acknowledgment.acknowledge();
                return;
            }
            if(unwrappedPayload instanceof CustomerCreatedFailed) {
                service.onCreateCustomerCustomerEvent$CustomerCreatedFailed(MessageBuilder.createMessage((CustomerCreatedFailed) unwrappedPayload, new MessageHeaders(headers)));
                acknowledgment.acknowledge();
                return;
            }
            log.warn("Received message without any business handler: [payload: {}]", unwrappedPayload.getClass().getName());
            service.defaultHandler(MessageBuilder.createMessage(unwrappedPayload, new MessageHeaders(headers)));
            acknowledgment.acknowledge();
        } catch (Exception e) {
            log.error("Error processing message", e);
            throw e; // Let RetryableTopic handle retries and DLQ
        }
    }

    protected Object unwrap(Object payload) {
        if(envelopeUnWrapper != null) {
            return envelopeUnWrapper.unwrap(payload);
        }
        return payload;
    }

    public interface EnvelopeUnWrapper {
        public Object unwrap(Object payload);
    }
}
