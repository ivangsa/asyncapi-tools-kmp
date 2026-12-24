package io.example.api.producer;

import java.util.ArrayList;
import java.util.Map;
import java.util.HashMap;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationContext;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageHeaders;
import org.springframework.messaging.support.MessageBuilder;

import io.example.billing.avro.OrderPaid;
import io.example.orders.avro.OrderPlaced;

/**
 * 
 */
@jakarta.annotation.Generated(value = "asyncapi-generator:spring")
public class InMemoryDefaultServiceEventsProducer implements DefaultServiceEventsProducer {

    protected Logger log = LoggerFactory.getLogger(getClass());

    protected ApplicationContext applicationContext;
    public InMemoryDefaultServiceEventsProducer withApplicationContext(ApplicationContext applicationContext) {
        this.applicationContext = applicationContext;
        return this;
    }

    public String publishOrderBindingName = "publish-order";

    protected Map<String, List<Message>> capturedMessages = new HashMap<>();
    public Map<String, List<Message>> getCapturedMessages() {
        return capturedMessages;
    }
    public List<Message> getPublishOrderCapturedMessages() {
        return getCapturedMessages(publishOrderBindingName);
    }
    public List<Message> getCapturedMessages(String bindingName) {
        return capturedMessages.getOrDefault(bindingName, new ArrayList<>());
    }
    private boolean appendCapturedMessage(String bindingName, Message message) {
        if(capturedMessages.containsKey(bindingName)) {
            capturedMessages.get(bindingName).add(message);
        } else {
            capturedMessages.put(bindingName, new ArrayList<>(List.of(message)));
        }
        return true;
    }

    /**
     * 
     */
    public boolean publishOrder(OrderPlaced payload, OrderPlacedHeaders headers) {
        log.debug("Capturing message to topic: {}", publishOrderBindingName);
        var _headers = new OrderPlacedHeaders();
        if (headers != null) {
            _headers.putAll(headers);
        }
        _headers.remove("kafka_messageKey", null);
        Message message = MessageBuilder.createMessage(wrapNullPayload(payload), new MessageHeaders(_headers));
        return appendCapturedMessage(publishOrderBindingName, message);
    }

    /**
     * 
     */
    public boolean publishOrder(OrderPaid payload, OrderPaidHeaders headers) {
        log.debug("Capturing message to topic: {}", publishOrderBindingName);
        var _headers = new OrderPaidHeaders();
        if (headers != null) {
            _headers.putAll(headers);
        }
        _headers.remove("kafka_messageKey", null);
        Message message = MessageBuilder.createMessage(wrapNullPayload(payload), new MessageHeaders(_headers));
        return appendCapturedMessage(publishOrderBindingName, message);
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
