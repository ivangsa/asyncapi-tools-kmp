package io.example.api.consumer;

import java.util.Map;
import org.springframework.messaging.Message;
import io.example.api.model.*;
import java.time.Instant;
import java.time.LocalDate;

/**
* 
*/
@jakarta.annotation.Generated(value = "asyncapi-generator:spring-kafka")@org.springframework.aot.generate.Generated
public interface ICustomerEventsChannelConsumerService {

    /**
     * 
     */
    void onCreateCustomerCustomerEvent$CustomerDeleted(Message<CustomerDeleted> msg);
    /**
     * 
     */
    void onCreateCustomerCustomerEvent$CustomerEvent(Message<CustomerEvent> msg);
    /**
     * 
     */
    void onCreateCustomerCustomerEvent$CustomerUpdated(Message<CustomerUpdated> msg);
    /**
     * 
     */
    void onCreateCustomerCustomerEvent$CustomerCreated(Message<CustomerCreated> msg);
    /**
     * 
     */
    void onCreateCustomerCustomerEvent$CustomerCreatedFailed(Message<CustomerCreatedFailed> msg);
    /**
     * 
     */
    void onCreateCustomerCustomerCreated$CustomerDeleted(Message<CustomerDeleted> msg);
    /**
     * 
     */
    void onCreateCustomerCustomerCreated$CustomerEvent(Message<CustomerEvent> msg);
    /**
     * 
     */
    void onCreateCustomerCustomerCreated$CustomerUpdated(Message<CustomerUpdated> msg);
    /**
     * 
     */
    void onCreateCustomerCustomerCreated$CustomerCreated(Message<CustomerCreated> msg);
    /**
     * 
     */
    void onCreateCustomerCustomerCreated$CustomerCreatedFailed(Message<CustomerCreatedFailed> msg);
    /**
     * 
     */
    void onCreateCustomerCustomerCreatedFailed$CustomerDeleted(Message<CustomerDeleted> msg);
    /**
     * 
     */
    void onCreateCustomerCustomerCreatedFailed$CustomerEvent(Message<CustomerEvent> msg);
    /**
     * 
     */
    void onCreateCustomerCustomerCreatedFailed$CustomerUpdated(Message<CustomerUpdated> msg);
    /**
     * 
     */
    void onCreateCustomerCustomerCreatedFailed$CustomerCreated(Message<CustomerCreated> msg);
    /**
     * 
     */
    void onCreateCustomerCustomerCreatedFailed$CustomerCreatedFailed(Message<CustomerCreatedFailed> msg);
    /**
     * 
     */
    void onUpdateCustomerCustomerEvent$CustomerDeleted(Message<CustomerDeleted> msg);
    /**
     * 
     */
    void onUpdateCustomerCustomerEvent$CustomerEvent(Message<CustomerEvent> msg);
    /**
     * 
     */
    void onUpdateCustomerCustomerEvent$CustomerUpdated(Message<CustomerUpdated> msg);
    /**
     * 
     */
    void onUpdateCustomerCustomerEvent$CustomerCreated(Message<CustomerCreated> msg);
    /**
     * 
     */
    void onUpdateCustomerCustomerEvent$CustomerCreatedFailed(Message<CustomerCreatedFailed> msg);
    /**
     * 
     */
    void onUpdateCustomerCustomerUpdated$CustomerDeleted(Message<CustomerDeleted> msg);
    /**
     * 
     */
    void onUpdateCustomerCustomerUpdated$CustomerEvent(Message<CustomerEvent> msg);
    /**
     * 
     */
    void onUpdateCustomerCustomerUpdated$CustomerUpdated(Message<CustomerUpdated> msg);
    /**
     * 
     */
    void onUpdateCustomerCustomerUpdated$CustomerCreated(Message<CustomerCreated> msg);
    /**
     * 
     */
    void onUpdateCustomerCustomerUpdated$CustomerCreatedFailed(Message<CustomerCreatedFailed> msg);
    /**
     * 
     */
    void onDeleteCustomerCustomerDeleted$CustomerDeleted(Message<CustomerDeleted> msg);
    /**
     * 
     */
    void onDeleteCustomerCustomerDeleted$CustomerEvent(Message<CustomerEvent> msg);
    /**
     * 
     */
    void onDeleteCustomerCustomerDeleted$CustomerUpdated(Message<CustomerUpdated> msg);
    /**
     * 
     */
    void onDeleteCustomerCustomerDeleted$CustomerCreated(Message<CustomerCreated> msg);
    /**
     * 
     */
    void onDeleteCustomerCustomerDeleted$CustomerCreatedFailed(Message<CustomerCreatedFailed> msg);
/**
     * Default method for handling unknown messages or tombstone records (null record values).
     */
    default void defaultHandler(Message msg) {
        var payload = msg.getPayload();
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
