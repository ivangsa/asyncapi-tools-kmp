package io.example.api.consumer;

import java.util.Map;
import io.example.billing.avro.OrderPaid;
import io.example.orders.avro.OrderPlaced;

/**
* 
*/
@jakarta.annotation.Generated(value = "asyncapi-generator:spring")
public interface IOrdersConsumerService {

    /**
     * 
     */
    void onOrder(OrderPlaced payload, OrderPlacedHeaders headers);
    /**
     * 
     */
    void onOrder(OrderPaid payload, OrderPaidHeaders headers);

    /**
     * Default method for handling unknown messages or tombstone records (null record values).
     */
    default void defaultHandler(Object payload, Map<String, Object> headers) {
        throw new UnsupportedOperationException("Payload type not supported: " + (payload != null? payload.getClass().getName() : null));
    };

    static class OrderPlacedHeaders extends java.util.HashMap<String, Object> {
        public String tenant() {
            return (String) get("tenant");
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
