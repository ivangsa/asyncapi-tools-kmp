package io.example.api.producer;

import io.example.api.model.*;
import java.time.Instant;
import java.time.LocalDate;

/**
 * 
 */
@jakarta.annotation.Generated(value = "asyncapi-generator:spring")
public interface DefaultServiceEventsProducer {

    /**
     * 
     */
    boolean onCreateCustomerCustomerEvent(CustomerDeleted payload, CustomerDeletedHeaders headers);
    default boolean onCreateCustomerCustomerEvent(CustomerDeleted payload) {
        return onCreateCustomerCustomerEvent(payload, null);
    };

    /**
     * 
     */
    boolean onCreateCustomerCustomerEvent(CustomerEvent payload, CustomerEventHeaders headers);
    default boolean onCreateCustomerCustomerEvent(CustomerEvent payload) {
        return onCreateCustomerCustomerEvent(payload, null);
    };

    /**
     * 
     */
    boolean onCreateCustomerCustomerEvent(CustomerUpdated payload, CustomerUpdatedHeaders headers);
    default boolean onCreateCustomerCustomerEvent(CustomerUpdated payload) {
        return onCreateCustomerCustomerEvent(payload, null);
    };

    /**
     * 
     */
    boolean onCreateCustomerCustomerEvent(CustomerCreated payload, CustomerCreatedHeaders headers);
    default boolean onCreateCustomerCustomerEvent(CustomerCreated payload) {
        return onCreateCustomerCustomerEvent(payload, null);
    };

    /**
     * 
     */
    boolean onCreateCustomerCustomerEvent(CustomerCreatedFailed payload, CustomerCreatedFailedHeaders headers);
    default boolean onCreateCustomerCustomerEvent(CustomerCreatedFailed payload) {
        return onCreateCustomerCustomerEvent(payload, null);
    };

    /**
     * 
     */
    boolean onCreateCustomerCustomerCreated(CustomerDeleted payload, CustomerDeletedHeaders headers);
    default boolean onCreateCustomerCustomerCreated(CustomerDeleted payload) {
        return onCreateCustomerCustomerCreated(payload, null);
    };

    /**
     * 
     */
    boolean onCreateCustomerCustomerCreated(CustomerEvent payload, CustomerEventHeaders headers);
    default boolean onCreateCustomerCustomerCreated(CustomerEvent payload) {
        return onCreateCustomerCustomerCreated(payload, null);
    };

    /**
     * 
     */
    boolean onCreateCustomerCustomerCreated(CustomerUpdated payload, CustomerUpdatedHeaders headers);
    default boolean onCreateCustomerCustomerCreated(CustomerUpdated payload) {
        return onCreateCustomerCustomerCreated(payload, null);
    };

    /**
     * 
     */
    boolean onCreateCustomerCustomerCreated(CustomerCreated payload, CustomerCreatedHeaders headers);
    default boolean onCreateCustomerCustomerCreated(CustomerCreated payload) {
        return onCreateCustomerCustomerCreated(payload, null);
    };

    /**
     * 
     */
    boolean onCreateCustomerCustomerCreated(CustomerCreatedFailed payload, CustomerCreatedFailedHeaders headers);
    default boolean onCreateCustomerCustomerCreated(CustomerCreatedFailed payload) {
        return onCreateCustomerCustomerCreated(payload, null);
    };

    /**
     * 
     */
    boolean onCreateCustomerCustomerCreatedFailed(CustomerDeleted payload, CustomerDeletedHeaders headers);
    default boolean onCreateCustomerCustomerCreatedFailed(CustomerDeleted payload) {
        return onCreateCustomerCustomerCreatedFailed(payload, null);
    };

    /**
     * 
     */
    boolean onCreateCustomerCustomerCreatedFailed(CustomerEvent payload, CustomerEventHeaders headers);
    default boolean onCreateCustomerCustomerCreatedFailed(CustomerEvent payload) {
        return onCreateCustomerCustomerCreatedFailed(payload, null);
    };

    /**
     * 
     */
    boolean onCreateCustomerCustomerCreatedFailed(CustomerUpdated payload, CustomerUpdatedHeaders headers);
    default boolean onCreateCustomerCustomerCreatedFailed(CustomerUpdated payload) {
        return onCreateCustomerCustomerCreatedFailed(payload, null);
    };

    /**
     * 
     */
    boolean onCreateCustomerCustomerCreatedFailed(CustomerCreated payload, CustomerCreatedHeaders headers);
    default boolean onCreateCustomerCustomerCreatedFailed(CustomerCreated payload) {
        return onCreateCustomerCustomerCreatedFailed(payload, null);
    };

    /**
     * 
     */
    boolean onCreateCustomerCustomerCreatedFailed(CustomerCreatedFailed payload, CustomerCreatedFailedHeaders headers);
    default boolean onCreateCustomerCustomerCreatedFailed(CustomerCreatedFailed payload) {
        return onCreateCustomerCustomerCreatedFailed(payload, null);
    };

    /**
     * 
     */
    boolean onUpdateCustomerCustomerEvent(CustomerDeleted payload, CustomerDeletedHeaders headers);
    default boolean onUpdateCustomerCustomerEvent(CustomerDeleted payload) {
        return onUpdateCustomerCustomerEvent(payload, null);
    };

    /**
     * 
     */
    boolean onUpdateCustomerCustomerEvent(CustomerEvent payload, CustomerEventHeaders headers);
    default boolean onUpdateCustomerCustomerEvent(CustomerEvent payload) {
        return onUpdateCustomerCustomerEvent(payload, null);
    };

    /**
     * 
     */
    boolean onUpdateCustomerCustomerEvent(CustomerUpdated payload, CustomerUpdatedHeaders headers);
    default boolean onUpdateCustomerCustomerEvent(CustomerUpdated payload) {
        return onUpdateCustomerCustomerEvent(payload, null);
    };

    /**
     * 
     */
    boolean onUpdateCustomerCustomerEvent(CustomerCreated payload, CustomerCreatedHeaders headers);
    default boolean onUpdateCustomerCustomerEvent(CustomerCreated payload) {
        return onUpdateCustomerCustomerEvent(payload, null);
    };

    /**
     * 
     */
    boolean onUpdateCustomerCustomerEvent(CustomerCreatedFailed payload, CustomerCreatedFailedHeaders headers);
    default boolean onUpdateCustomerCustomerEvent(CustomerCreatedFailed payload) {
        return onUpdateCustomerCustomerEvent(payload, null);
    };

    /**
     * 
     */
    boolean onUpdateCustomerCustomerUpdated(CustomerDeleted payload, CustomerDeletedHeaders headers);
    default boolean onUpdateCustomerCustomerUpdated(CustomerDeleted payload) {
        return onUpdateCustomerCustomerUpdated(payload, null);
    };

    /**
     * 
     */
    boolean onUpdateCustomerCustomerUpdated(CustomerEvent payload, CustomerEventHeaders headers);
    default boolean onUpdateCustomerCustomerUpdated(CustomerEvent payload) {
        return onUpdateCustomerCustomerUpdated(payload, null);
    };

    /**
     * 
     */
    boolean onUpdateCustomerCustomerUpdated(CustomerUpdated payload, CustomerUpdatedHeaders headers);
    default boolean onUpdateCustomerCustomerUpdated(CustomerUpdated payload) {
        return onUpdateCustomerCustomerUpdated(payload, null);
    };

    /**
     * 
     */
    boolean onUpdateCustomerCustomerUpdated(CustomerCreated payload, CustomerCreatedHeaders headers);
    default boolean onUpdateCustomerCustomerUpdated(CustomerCreated payload) {
        return onUpdateCustomerCustomerUpdated(payload, null);
    };

    /**
     * 
     */
    boolean onUpdateCustomerCustomerUpdated(CustomerCreatedFailed payload, CustomerCreatedFailedHeaders headers);
    default boolean onUpdateCustomerCustomerUpdated(CustomerCreatedFailed payload) {
        return onUpdateCustomerCustomerUpdated(payload, null);
    };

    /**
     * 
     */
    boolean onDeleteCustomerCustomerDeleted(CustomerDeleted payload, CustomerDeletedHeaders headers);
    default boolean onDeleteCustomerCustomerDeleted(CustomerDeleted payload) {
        return onDeleteCustomerCustomerDeleted(payload, null);
    };

    /**
     * 
     */
    boolean onDeleteCustomerCustomerDeleted(CustomerEvent payload, CustomerEventHeaders headers);
    default boolean onDeleteCustomerCustomerDeleted(CustomerEvent payload) {
        return onDeleteCustomerCustomerDeleted(payload, null);
    };

    /**
     * 
     */
    boolean onDeleteCustomerCustomerDeleted(CustomerUpdated payload, CustomerUpdatedHeaders headers);
    default boolean onDeleteCustomerCustomerDeleted(CustomerUpdated payload) {
        return onDeleteCustomerCustomerDeleted(payload, null);
    };

    /**
     * 
     */
    boolean onDeleteCustomerCustomerDeleted(CustomerCreated payload, CustomerCreatedHeaders headers);
    default boolean onDeleteCustomerCustomerDeleted(CustomerCreated payload) {
        return onDeleteCustomerCustomerDeleted(payload, null);
    };

    /**
     * 
     */
    boolean onDeleteCustomerCustomerDeleted(CustomerCreatedFailed payload, CustomerCreatedFailedHeaders headers);
    default boolean onDeleteCustomerCustomerDeleted(CustomerCreatedFailed payload) {
        return onDeleteCustomerCustomerDeleted(payload, null);
    };

    static class CustomerDeletedHeaders extends java.util.HashMap<String, Object> {
        static java.util.Map<String, String> _runtimeheaders = java.util.Map.ofEntries(java.util.Map.entry("kafka_messageKey", "$message.payload#/id"), java.util.Map.entry("tracingId", "$tracingIdSupplier"));
        /** This header value will be populated automatically at runtime */
        public CustomerDeletedHeaders kafka_messageKey(String kafka_messageKey) {
            return set("kafka_messageKey", kafka_messageKey);
        }
        /** This header value will be populated automatically at runtime */
        public CustomerDeletedHeaders tracingId(String tracingId) {
            return set("tracingId", tracingId);
        }
        public CustomerDeletedHeaders set(String header, Object value) {
            put(header, value);
            return this;
        }
    }

    static class CustomerEventHeaders extends java.util.HashMap<String, Object> {
        static java.util.Map<String, String> _runtimeheaders = java.util.Map.ofEntries(java.util.Map.entry("kafka_messageKey", "$message.payload#/id"), java.util.Map.entry("tracingId", "$tracingIdSupplier"));
        /** This header value will be populated automatically at runtime */
        public CustomerEventHeaders kafka_messageKey(String kafka_messageKey) {
            return set("kafka_messageKey", kafka_messageKey);
        }
        /** This header value will be populated automatically at runtime */
        public CustomerEventHeaders tracingId(String tracingId) {
            return set("tracingId", tracingId);
        }
        /** Event production timestamp */
        public CustomerEventHeaders producedAt(Instant producedAt) {
            return set("producedAt", producedAt);
        }
        /** Event effective date */
        public CustomerEventHeaders effectiveDate(LocalDate effectiveDate) {
            return set("effectiveDate", effectiveDate);
        }
        public CustomerEventHeaders set(String header, Object value) {
            put(header, value);
            return this;
        }
    }

    static class CustomerUpdatedHeaders extends java.util.HashMap<String, Object> {
        static java.util.Map<String, String> _runtimeheaders = java.util.Map.ofEntries(java.util.Map.entry("kafka_messageKey", "$message.payload#/id"), java.util.Map.entry("tracingId", "$tracingIdSupplier"));
        /** This header value will be populated automatically at runtime */
        public CustomerUpdatedHeaders kafka_messageKey(String kafka_messageKey) {
            return set("kafka_messageKey", kafka_messageKey);
        }
        /** This header value will be populated automatically at runtime */
        public CustomerUpdatedHeaders tracingId(String tracingId) {
            return set("tracingId", tracingId);
        }
        public CustomerUpdatedHeaders set(String header, Object value) {
            put(header, value);
            return this;
        }
    }

    static class CustomerCreatedHeaders extends java.util.HashMap<String, Object> {
        static java.util.Map<String, String> _runtimeheaders = java.util.Map.ofEntries(java.util.Map.entry("kafka_messageKey", "$message.payload#/id"), java.util.Map.entry("tracingId", "$tracingIdSupplier"));
        /** This header value will be populated automatically at runtime */
        public CustomerCreatedHeaders kafka_messageKey(String kafka_messageKey) {
            return set("kafka_messageKey", kafka_messageKey);
        }
        /** This header value will be populated automatically at runtime */
        public CustomerCreatedHeaders tracingId(String tracingId) {
            return set("tracingId", tracingId);
        }
        public CustomerCreatedHeaders set(String header, Object value) {
            put(header, value);
            return this;
        }
    }

    static class CustomerCreatedFailedHeaders extends java.util.HashMap<String, Object> {
        static java.util.Map<String, String> _runtimeheaders = java.util.Map.ofEntries(java.util.Map.entry("kafka_messageKey", "$message.payload#/id"), java.util.Map.entry("tracingId", "$tracingIdSupplier"));
        /** This header value will be populated automatically at runtime */
        public CustomerCreatedFailedHeaders kafka_messageKey(String kafka_messageKey) {
            return set("kafka_messageKey", kafka_messageKey);
        }
        /** This header value will be populated automatically at runtime */
        public CustomerCreatedFailedHeaders tracingId(String tracingId) {
            return set("tracingId", tracingId);
        }
        public CustomerCreatedFailedHeaders set(String header, Object value) {
            put(header, value);
            return this;
        }
    }
}
