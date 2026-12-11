package io.example.api.consumer;

import java.util.Map;
import io.example.api.model.*;
import java.time.Instant;
import java.time.LocalDate;

/**
* 
*/
@jakarta.annotation.Generated(value = "asyncapi-generator:spring-kafka")
public interface ICustomerEventsChannelConsumerService {

    /**
     * 
     */
    void onCreateCustomerCustomerEvent(CustomerDeleted payload, CustomerDeletedHeaders headers);
    /**
     * 
     */
    void onCreateCustomerCustomerEvent(CustomerEvent payload, CustomerEventHeaders headers);
    /**
     * 
     */
    void onCreateCustomerCustomerEvent(CustomerUpdated payload, CustomerUpdatedHeaders headers);
    /**
     * 
     */
    void onCreateCustomerCustomerEvent(CustomerCreated payload, CustomerCreatedHeaders headers);
    /**
     * 
     */
    void onCreateCustomerCustomerEvent(CustomerCreatedFailed payload, CustomerCreatedFailedHeaders headers);
    /**
     * 
     */
    void onCreateCustomerCustomerCreated(CustomerDeleted payload, CustomerDeletedHeaders headers);
    /**
     * 
     */
    void onCreateCustomerCustomerCreated(CustomerEvent payload, CustomerEventHeaders headers);
    /**
     * 
     */
    void onCreateCustomerCustomerCreated(CustomerUpdated payload, CustomerUpdatedHeaders headers);
    /**
     * 
     */
    void onCreateCustomerCustomerCreated(CustomerCreated payload, CustomerCreatedHeaders headers);
    /**
     * 
     */
    void onCreateCustomerCustomerCreated(CustomerCreatedFailed payload, CustomerCreatedFailedHeaders headers);
    /**
     * 
     */
    void onCreateCustomerCustomerCreatedFailed(CustomerDeleted payload, CustomerDeletedHeaders headers);
    /**
     * 
     */
    void onCreateCustomerCustomerCreatedFailed(CustomerEvent payload, CustomerEventHeaders headers);
    /**
     * 
     */
    void onCreateCustomerCustomerCreatedFailed(CustomerUpdated payload, CustomerUpdatedHeaders headers);
    /**
     * 
     */
    void onCreateCustomerCustomerCreatedFailed(CustomerCreated payload, CustomerCreatedHeaders headers);
    /**
     * 
     */
    void onCreateCustomerCustomerCreatedFailed(CustomerCreatedFailed payload, CustomerCreatedFailedHeaders headers);
    /**
     * 
     */
    void onUpdateCustomerCustomerEvent(CustomerDeleted payload, CustomerDeletedHeaders headers);
    /**
     * 
     */
    void onUpdateCustomerCustomerEvent(CustomerEvent payload, CustomerEventHeaders headers);
    /**
     * 
     */
    void onUpdateCustomerCustomerEvent(CustomerUpdated payload, CustomerUpdatedHeaders headers);
    /**
     * 
     */
    void onUpdateCustomerCustomerEvent(CustomerCreated payload, CustomerCreatedHeaders headers);
    /**
     * 
     */
    void onUpdateCustomerCustomerEvent(CustomerCreatedFailed payload, CustomerCreatedFailedHeaders headers);
    /**
     * 
     */
    void onUpdateCustomerCustomerUpdated(CustomerDeleted payload, CustomerDeletedHeaders headers);
    /**
     * 
     */
    void onUpdateCustomerCustomerUpdated(CustomerEvent payload, CustomerEventHeaders headers);
    /**
     * 
     */
    void onUpdateCustomerCustomerUpdated(CustomerUpdated payload, CustomerUpdatedHeaders headers);
    /**
     * 
     */
    void onUpdateCustomerCustomerUpdated(CustomerCreated payload, CustomerCreatedHeaders headers);
    /**
     * 
     */
    void onUpdateCustomerCustomerUpdated(CustomerCreatedFailed payload, CustomerCreatedFailedHeaders headers);
    /**
     * 
     */
    void onDeleteCustomerCustomerDeleted(CustomerDeleted payload, CustomerDeletedHeaders headers);
    /**
     * 
     */
    void onDeleteCustomerCustomerDeleted(CustomerEvent payload, CustomerEventHeaders headers);
    /**
     * 
     */
    void onDeleteCustomerCustomerDeleted(CustomerUpdated payload, CustomerUpdatedHeaders headers);
    /**
     * 
     */
    void onDeleteCustomerCustomerDeleted(CustomerCreated payload, CustomerCreatedHeaders headers);
    /**
     * 
     */
    void onDeleteCustomerCustomerDeleted(CustomerCreatedFailed payload, CustomerCreatedFailedHeaders headers);
/**
     * Default method for handling unknown messages or tombstone records (null record values).
     */
    default void defaultHandler(Object payload, Map<String, Object> headers) {
        throw new UnsupportedOperationException("Payload type not supported: " + (payload != null? payload.getClass().getName() : null));
    };


    static class CustomerDeletedHeaders extends java.util.HashMap<String, Object> {
        /** This header value will be populated automatically at runtime */
        public String kafka_messageKey() {
            return (String) get("kafka_receivedMessageKey");
        }
        /** This header value will be populated automatically at runtime */
        public String tracingId() {
            return (String) get("tracingId");
        }
        public CustomerDeletedHeaders set(String header, Object value) {
            put(header, value);
            return this;
        }
    }

    static class CustomerEventHeaders extends java.util.HashMap<String, Object> {
        /** This header value will be populated automatically at runtime */
        public String kafka_messageKey() {
            return (String) get("kafka_receivedMessageKey");
        }
        /** This header value will be populated automatically at runtime */
        public String tracingId() {
            return (String) get("tracingId");
        }
        /** Event production timestamp */
        public Instant producedAt() {
            return (Instant) get("producedAt");
        }
        /** Event effective date */
        public LocalDate effectiveDate() {
            return (LocalDate) get("effectiveDate");
        }
        public CustomerEventHeaders set(String header, Object value) {
            put(header, value);
            return this;
        }
    }

    static class CustomerUpdatedHeaders extends java.util.HashMap<String, Object> {
        /** This header value will be populated automatically at runtime */
        public String kafka_messageKey() {
            return (String) get("kafka_receivedMessageKey");
        }
        /** This header value will be populated automatically at runtime */
        public String tracingId() {
            return (String) get("tracingId");
        }
        public CustomerUpdatedHeaders set(String header, Object value) {
            put(header, value);
            return this;
        }
    }

    static class CustomerCreatedHeaders extends java.util.HashMap<String, Object> {
        /** This header value will be populated automatically at runtime */
        public String kafka_messageKey() {
            return (String) get("kafka_receivedMessageKey");
        }
        /** This header value will be populated automatically at runtime */
        public String tracingId() {
            return (String) get("tracingId");
        }
        public CustomerCreatedHeaders set(String header, Object value) {
            put(header, value);
            return this;
        }
    }

    static class CustomerCreatedFailedHeaders extends java.util.HashMap<String, Object> {
        /** This header value will be populated automatically at runtime */
        public String kafka_messageKey() {
            return (String) get("kafka_receivedMessageKey");
        }
        /** This header value will be populated automatically at runtime */
        public String tracingId() {
            return (String) get("tracingId");
        }
        public CustomerCreatedFailedHeaders set(String header, Object value) {
            put(header, value);
            return this;
        }
    }
}
