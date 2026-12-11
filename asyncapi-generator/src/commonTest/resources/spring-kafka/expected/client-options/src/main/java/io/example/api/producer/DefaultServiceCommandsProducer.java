package io.example.api.producer;

import io.example.api.model.*;


/**
 * 
 */
@jakarta.annotation.Generated(value = "asyncapi-generator:spring-kafka")@org.springframework.aot.generate.Generated
public interface DefaultServiceCommandsProducer {

    /**
     * 
     */
    boolean createCustomer(CustomerInput payload, CustomerInputHeaders headers);
    default boolean createCustomer(CustomerInput payload) {
        return createCustomer(payload, null);
    };


    static class CustomerInputHeaders extends java.util.HashMap<String, Object> {
        static java.util.Map<String, String> _runtimeheaders = java.util.Map.ofEntries(java.util.Map.entry("kafka_messageKey", "$message.payload#/id"), java.util.Map.entry("tracingId", "$tracingIdSupplier"));
        /** This header value will be populated automatically at runtime */
        public CustomerInputHeaders kafka_messageKey(String kafka_messageKey) {
            return set("kafka_messageKey", kafka_messageKey);
        }
        /** This header value will be populated automatically at runtime */
        public CustomerInputHeaders tracingId(String tracingId) {
            return set("tracingId", tracingId);
        }
        public CustomerInputHeaders set(String header, Object value) {
            put(header, value);
            return this;
        }
    }
}
