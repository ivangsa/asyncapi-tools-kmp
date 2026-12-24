package io.example.api.producer;

import io.example.billing.avro.OrderPaid;
import io.example.orders.avro.OrderPlaced;

/**
 * 
 */
@jakarta.annotation.Generated(value = "asyncapi-generator:spring")
public interface DefaultServiceEventsProducer {

    /**
     * 
     */
    boolean publishOrder(OrderPlaced payload, OrderPlacedHeaders headers);
    default boolean publishOrder(OrderPlaced payload) {
        return publishOrder(payload, null);
    };

    /**
     * 
     */
    boolean publishOrder(OrderPaid payload, OrderPaidHeaders headers);
    default boolean publishOrder(OrderPaid payload) {
        return publishOrder(payload, null);
    };

    static class OrderPlacedHeaders extends java.util.HashMap<String, Object> {
        public OrderPlacedHeaders tenant(String tenant) {
            return set("tenant", tenant);
        }
        public OrderPlacedHeaders set(String header, Object value) {
            put(header, value);
            return this;
        }
    }

    static class OrderPaidHeaders extends java.util.HashMap<String, Object> {
        public OrderPaidHeaders set(String header, Object value) {
            put(header, value);
            return this;
        }
    }
}
