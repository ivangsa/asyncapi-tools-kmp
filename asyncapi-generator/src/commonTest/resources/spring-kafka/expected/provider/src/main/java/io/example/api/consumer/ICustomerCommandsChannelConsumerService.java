package io.example.api.consumer;

import java.util.Map;
import io.example.api.model.*;


/**
* 
*/
@jakarta.annotation.Generated(value = "asyncapi-generator:spring-kafka")
public interface ICustomerCommandsChannelConsumerService {

    /**
     * 
     */
    void createCustomer(CustomerInput payload, CustomerInputHeaders headers);
/**
     * Default method for handling unknown messages or tombstone records (null record values).
     */
    default void defaultHandler(Object payload, Map<String, Object> headers) {
        throw new UnsupportedOperationException("Payload type not supported: " + (payload != null? payload.getClass().getName() : null));
    };


    static class CustomerInputHeaders extends java.util.HashMap<String, Object> {
        /** This header value will be populated automatically at runtime */
        public String kafka_messageKey() {
            return (String) get("kafka_receivedMessageKey");
        }
        /** This header value will be populated automatically at runtime */
        public String tracingId() {
            return (String) get("tracingId");
        }
        public CustomerInputHeaders set(String header, Object value) {
            put(header, value);
            return this;
        }
    }
}
