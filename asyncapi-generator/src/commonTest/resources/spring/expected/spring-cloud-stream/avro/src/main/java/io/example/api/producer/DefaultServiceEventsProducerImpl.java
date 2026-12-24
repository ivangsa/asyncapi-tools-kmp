package io.example.api.producer;

import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cloud.stream.function.StreamBridge;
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

    protected final StreamBridge streamBridge;
    protected final ApplicationContext applicationContext;
    public String ordersBindingName = "orders-out";

    public DefaultServiceEventsProducerImpl(StreamBridge streamBridge, ApplicationContext applicationContext) {
        this.streamBridge = streamBridge;
        this.applicationContext = applicationContext;
    }

    /**
     * 
     */
    public boolean publishOrder(OrderPlaced payload, OrderPlacedHeaders headers) {
        log.debug("Sending message to topic: {}", ordersBindingName);
        var _headers = new OrderPlacedHeaders();
        if (headers != null) {
            _headers.putAll(headers);
        }
        _headers.remove("kafka_messageKey", null);
        Message message = MessageBuilder.createMessage(wrapNullPayload(payload), new MessageHeaders(_headers));
        return streamBridge.send(ordersBindingName, message);
    }

    /**
     * 
     */
    public boolean publishOrder(OrderPaid payload, OrderPaidHeaders headers) {
        log.debug("Sending message to topic: {}", ordersBindingName);
        var _headers = new OrderPaidHeaders();
        if (headers != null) {
            _headers.putAll(headers);
        }
        _headers.remove("kafka_messageKey", null);
        Message message = MessageBuilder.createMessage(wrapNullPayload(payload), new MessageHeaders(_headers));
        return streamBridge.send(ordersBindingName, message);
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
