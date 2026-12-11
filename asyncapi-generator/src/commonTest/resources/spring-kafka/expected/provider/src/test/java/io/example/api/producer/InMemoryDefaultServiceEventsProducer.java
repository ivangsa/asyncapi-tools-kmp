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

import io.example.api.model.*;

/**
 * 
 */
@jakarta.annotation.Generated(value = "asyncapi-generator:spring-kafka")
public class InMemoryDefaultServiceEventsProducer implements DefaultServiceEventsProducer {

    protected Logger log = LoggerFactory.getLogger(getClass());

    protected ApplicationContext applicationContext;
    public InMemoryDefaultServiceEventsProducer withApplicationContext(ApplicationContext applicationContext) {
        this.applicationContext = applicationContext;
        return this;
    }

    public String onCreateCustomerCustomerEventBindingName = "on-create-customer-customer-event";
    public String onCreateCustomerCustomerCreatedBindingName = "on-create-customer-customer-created";
    public String onCreateCustomerCustomerCreatedFailedBindingName = "on-create-customer-customer-created-failed";
    public String onUpdateCustomerCustomerEventBindingName = "on-update-customer-customer-event";
    public String onUpdateCustomerCustomerUpdatedBindingName = "on-update-customer-customer-updated";
    public String onDeleteCustomerCustomerDeletedBindingName = "on-delete-customer-customer-deleted";


    protected Map<String, List<Message>> capturedMessages = new HashMap<>();
    public Map<String, List<Message>> getCapturedMessages() {
        return capturedMessages;
    }
    public List<Message> getOnCreateCustomerCustomerEventCapturedMessages() {
        return getCapturedMessages(onCreateCustomerCustomerEventBindingName);
    }
    public List<Message> getOnCreateCustomerCustomerCreatedCapturedMessages() {
        return getCapturedMessages(onCreateCustomerCustomerCreatedBindingName);
    }
    public List<Message> getOnCreateCustomerCustomerCreatedFailedCapturedMessages() {
        return getCapturedMessages(onCreateCustomerCustomerCreatedFailedBindingName);
    }
    public List<Message> getOnUpdateCustomerCustomerEventCapturedMessages() {
        return getCapturedMessages(onUpdateCustomerCustomerEventBindingName);
    }
    public List<Message> getOnUpdateCustomerCustomerUpdatedCapturedMessages() {
        return getCapturedMessages(onUpdateCustomerCustomerUpdatedBindingName);
    }
    public List<Message> getOnDeleteCustomerCustomerDeletedCapturedMessages() {
        return getCapturedMessages(onDeleteCustomerCustomerDeletedBindingName);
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
    public boolean onCreateCustomerCustomerEvent(CustomerDeleted payload, CustomerDeletedHeaders headers) {
        log.debug("Capturing message to topic: {}", onCreateCustomerCustomerEventBindingName);
        var _headers = new CustomerDeletedHeaders();
        if (headers != null) {
            _headers.putAll(headers);
        }
        processRuntimeHeaders(payload, _headers, CustomerDeletedHeaders._runtimeheaders);
        _headers.remove("kafka_messageKey", null);
        Message message = MessageBuilder.createMessage(wrapNullPayload(payload), new MessageHeaders(_headers));
        return appendCapturedMessage(onCreateCustomerCustomerEventBindingName, message);
    }

    /**
     * 
     */
    public boolean onCreateCustomerCustomerEvent(CustomerEvent payload, CustomerEventHeaders headers) {
        log.debug("Capturing message to topic: {}", onCreateCustomerCustomerEventBindingName);
        var _headers = new CustomerEventHeaders();
        if (headers != null) {
            _headers.putAll(headers);
        }
        processRuntimeHeaders(payload, _headers, CustomerEventHeaders._runtimeheaders);
        _headers.remove("kafka_messageKey", null);
        Message message = MessageBuilder.createMessage(wrapNullPayload(payload), new MessageHeaders(_headers));
        return appendCapturedMessage(onCreateCustomerCustomerEventBindingName, message);
    }

    /**
     * 
     */
    public boolean onCreateCustomerCustomerEvent(CustomerUpdated payload, CustomerUpdatedHeaders headers) {
        log.debug("Capturing message to topic: {}", onCreateCustomerCustomerEventBindingName);
        var _headers = new CustomerUpdatedHeaders();
        if (headers != null) {
            _headers.putAll(headers);
        }
        processRuntimeHeaders(payload, _headers, CustomerUpdatedHeaders._runtimeheaders);
        _headers.remove("kafka_messageKey", null);
        Message message = MessageBuilder.createMessage(wrapNullPayload(payload), new MessageHeaders(_headers));
        return appendCapturedMessage(onCreateCustomerCustomerEventBindingName, message);
    }

    /**
     * 
     */
    public boolean onCreateCustomerCustomerEvent(CustomerCreated payload, CustomerCreatedHeaders headers) {
        log.debug("Capturing message to topic: {}", onCreateCustomerCustomerEventBindingName);
        var _headers = new CustomerCreatedHeaders();
        if (headers != null) {
            _headers.putAll(headers);
        }
        processRuntimeHeaders(payload, _headers, CustomerCreatedHeaders._runtimeheaders);
        _headers.remove("kafka_messageKey", null);
        Message message = MessageBuilder.createMessage(wrapNullPayload(payload), new MessageHeaders(_headers));
        return appendCapturedMessage(onCreateCustomerCustomerEventBindingName, message);
    }

    /**
     * 
     */
    public boolean onCreateCustomerCustomerEvent(CustomerCreatedFailed payload, CustomerCreatedFailedHeaders headers) {
        log.debug("Capturing message to topic: {}", onCreateCustomerCustomerEventBindingName);
        var _headers = new CustomerCreatedFailedHeaders();
        if (headers != null) {
            _headers.putAll(headers);
        }
        processRuntimeHeaders(payload, _headers, CustomerCreatedFailedHeaders._runtimeheaders);
        _headers.remove("kafka_messageKey", null);
        Message message = MessageBuilder.createMessage(wrapNullPayload(payload), new MessageHeaders(_headers));
        return appendCapturedMessage(onCreateCustomerCustomerEventBindingName, message);
    }

    /**
     * 
     */
    public boolean onCreateCustomerCustomerCreated(CustomerDeleted payload, CustomerDeletedHeaders headers) {
        log.debug("Capturing message to topic: {}", onCreateCustomerCustomerCreatedBindingName);
        var _headers = new CustomerDeletedHeaders();
        if (headers != null) {
            _headers.putAll(headers);
        }
        processRuntimeHeaders(payload, _headers, CustomerDeletedHeaders._runtimeheaders);
        _headers.remove("kafka_messageKey", null);
        Message message = MessageBuilder.createMessage(wrapNullPayload(payload), new MessageHeaders(_headers));
        return appendCapturedMessage(onCreateCustomerCustomerCreatedBindingName, message);
    }

    /**
     * 
     */
    public boolean onCreateCustomerCustomerCreated(CustomerEvent payload, CustomerEventHeaders headers) {
        log.debug("Capturing message to topic: {}", onCreateCustomerCustomerCreatedBindingName);
        var _headers = new CustomerEventHeaders();
        if (headers != null) {
            _headers.putAll(headers);
        }
        processRuntimeHeaders(payload, _headers, CustomerEventHeaders._runtimeheaders);
        _headers.remove("kafka_messageKey", null);
        Message message = MessageBuilder.createMessage(wrapNullPayload(payload), new MessageHeaders(_headers));
        return appendCapturedMessage(onCreateCustomerCustomerCreatedBindingName, message);
    }

    /**
     * 
     */
    public boolean onCreateCustomerCustomerCreated(CustomerUpdated payload, CustomerUpdatedHeaders headers) {
        log.debug("Capturing message to topic: {}", onCreateCustomerCustomerCreatedBindingName);
        var _headers = new CustomerUpdatedHeaders();
        if (headers != null) {
            _headers.putAll(headers);
        }
        processRuntimeHeaders(payload, _headers, CustomerUpdatedHeaders._runtimeheaders);
        _headers.remove("kafka_messageKey", null);
        Message message = MessageBuilder.createMessage(wrapNullPayload(payload), new MessageHeaders(_headers));
        return appendCapturedMessage(onCreateCustomerCustomerCreatedBindingName, message);
    }

    /**
     * 
     */
    public boolean onCreateCustomerCustomerCreated(CustomerCreated payload, CustomerCreatedHeaders headers) {
        log.debug("Capturing message to topic: {}", onCreateCustomerCustomerCreatedBindingName);
        var _headers = new CustomerCreatedHeaders();
        if (headers != null) {
            _headers.putAll(headers);
        }
        processRuntimeHeaders(payload, _headers, CustomerCreatedHeaders._runtimeheaders);
        _headers.remove("kafka_messageKey", null);
        Message message = MessageBuilder.createMessage(wrapNullPayload(payload), new MessageHeaders(_headers));
        return appendCapturedMessage(onCreateCustomerCustomerCreatedBindingName, message);
    }

    /**
     * 
     */
    public boolean onCreateCustomerCustomerCreated(CustomerCreatedFailed payload, CustomerCreatedFailedHeaders headers) {
        log.debug("Capturing message to topic: {}", onCreateCustomerCustomerCreatedBindingName);
        var _headers = new CustomerCreatedFailedHeaders();
        if (headers != null) {
            _headers.putAll(headers);
        }
        processRuntimeHeaders(payload, _headers, CustomerCreatedFailedHeaders._runtimeheaders);
        _headers.remove("kafka_messageKey", null);
        Message message = MessageBuilder.createMessage(wrapNullPayload(payload), new MessageHeaders(_headers));
        return appendCapturedMessage(onCreateCustomerCustomerCreatedBindingName, message);
    }

    /**
     * 
     */
    public boolean onCreateCustomerCustomerCreatedFailed(CustomerDeleted payload, CustomerDeletedHeaders headers) {
        log.debug("Capturing message to topic: {}", onCreateCustomerCustomerCreatedFailedBindingName);
        var _headers = new CustomerDeletedHeaders();
        if (headers != null) {
            _headers.putAll(headers);
        }
        processRuntimeHeaders(payload, _headers, CustomerDeletedHeaders._runtimeheaders);
        _headers.remove("kafka_messageKey", null);
        Message message = MessageBuilder.createMessage(wrapNullPayload(payload), new MessageHeaders(_headers));
        return appendCapturedMessage(onCreateCustomerCustomerCreatedFailedBindingName, message);
    }

    /**
     * 
     */
    public boolean onCreateCustomerCustomerCreatedFailed(CustomerEvent payload, CustomerEventHeaders headers) {
        log.debug("Capturing message to topic: {}", onCreateCustomerCustomerCreatedFailedBindingName);
        var _headers = new CustomerEventHeaders();
        if (headers != null) {
            _headers.putAll(headers);
        }
        processRuntimeHeaders(payload, _headers, CustomerEventHeaders._runtimeheaders);
        _headers.remove("kafka_messageKey", null);
        Message message = MessageBuilder.createMessage(wrapNullPayload(payload), new MessageHeaders(_headers));
        return appendCapturedMessage(onCreateCustomerCustomerCreatedFailedBindingName, message);
    }

    /**
     * 
     */
    public boolean onCreateCustomerCustomerCreatedFailed(CustomerUpdated payload, CustomerUpdatedHeaders headers) {
        log.debug("Capturing message to topic: {}", onCreateCustomerCustomerCreatedFailedBindingName);
        var _headers = new CustomerUpdatedHeaders();
        if (headers != null) {
            _headers.putAll(headers);
        }
        processRuntimeHeaders(payload, _headers, CustomerUpdatedHeaders._runtimeheaders);
        _headers.remove("kafka_messageKey", null);
        Message message = MessageBuilder.createMessage(wrapNullPayload(payload), new MessageHeaders(_headers));
        return appendCapturedMessage(onCreateCustomerCustomerCreatedFailedBindingName, message);
    }

    /**
     * 
     */
    public boolean onCreateCustomerCustomerCreatedFailed(CustomerCreated payload, CustomerCreatedHeaders headers) {
        log.debug("Capturing message to topic: {}", onCreateCustomerCustomerCreatedFailedBindingName);
        var _headers = new CustomerCreatedHeaders();
        if (headers != null) {
            _headers.putAll(headers);
        }
        processRuntimeHeaders(payload, _headers, CustomerCreatedHeaders._runtimeheaders);
        _headers.remove("kafka_messageKey", null);
        Message message = MessageBuilder.createMessage(wrapNullPayload(payload), new MessageHeaders(_headers));
        return appendCapturedMessage(onCreateCustomerCustomerCreatedFailedBindingName, message);
    }

    /**
     * 
     */
    public boolean onCreateCustomerCustomerCreatedFailed(CustomerCreatedFailed payload, CustomerCreatedFailedHeaders headers) {
        log.debug("Capturing message to topic: {}", onCreateCustomerCustomerCreatedFailedBindingName);
        var _headers = new CustomerCreatedFailedHeaders();
        if (headers != null) {
            _headers.putAll(headers);
        }
        processRuntimeHeaders(payload, _headers, CustomerCreatedFailedHeaders._runtimeheaders);
        _headers.remove("kafka_messageKey", null);
        Message message = MessageBuilder.createMessage(wrapNullPayload(payload), new MessageHeaders(_headers));
        return appendCapturedMessage(onCreateCustomerCustomerCreatedFailedBindingName, message);
    }

    /**
     * 
     */
    public boolean onUpdateCustomerCustomerEvent(CustomerDeleted payload, CustomerDeletedHeaders headers) {
        log.debug("Capturing message to topic: {}", onUpdateCustomerCustomerEventBindingName);
        var _headers = new CustomerDeletedHeaders();
        if (headers != null) {
            _headers.putAll(headers);
        }
        processRuntimeHeaders(payload, _headers, CustomerDeletedHeaders._runtimeheaders);
        _headers.remove("kafka_messageKey", null);
        Message message = MessageBuilder.createMessage(wrapNullPayload(payload), new MessageHeaders(_headers));
        return appendCapturedMessage(onUpdateCustomerCustomerEventBindingName, message);
    }

    /**
     * 
     */
    public boolean onUpdateCustomerCustomerEvent(CustomerEvent payload, CustomerEventHeaders headers) {
        log.debug("Capturing message to topic: {}", onUpdateCustomerCustomerEventBindingName);
        var _headers = new CustomerEventHeaders();
        if (headers != null) {
            _headers.putAll(headers);
        }
        processRuntimeHeaders(payload, _headers, CustomerEventHeaders._runtimeheaders);
        _headers.remove("kafka_messageKey", null);
        Message message = MessageBuilder.createMessage(wrapNullPayload(payload), new MessageHeaders(_headers));
        return appendCapturedMessage(onUpdateCustomerCustomerEventBindingName, message);
    }

    /**
     * 
     */
    public boolean onUpdateCustomerCustomerEvent(CustomerUpdated payload, CustomerUpdatedHeaders headers) {
        log.debug("Capturing message to topic: {}", onUpdateCustomerCustomerEventBindingName);
        var _headers = new CustomerUpdatedHeaders();
        if (headers != null) {
            _headers.putAll(headers);
        }
        processRuntimeHeaders(payload, _headers, CustomerUpdatedHeaders._runtimeheaders);
        _headers.remove("kafka_messageKey", null);
        Message message = MessageBuilder.createMessage(wrapNullPayload(payload), new MessageHeaders(_headers));
        return appendCapturedMessage(onUpdateCustomerCustomerEventBindingName, message);
    }

    /**
     * 
     */
    public boolean onUpdateCustomerCustomerEvent(CustomerCreated payload, CustomerCreatedHeaders headers) {
        log.debug("Capturing message to topic: {}", onUpdateCustomerCustomerEventBindingName);
        var _headers = new CustomerCreatedHeaders();
        if (headers != null) {
            _headers.putAll(headers);
        }
        processRuntimeHeaders(payload, _headers, CustomerCreatedHeaders._runtimeheaders);
        _headers.remove("kafka_messageKey", null);
        Message message = MessageBuilder.createMessage(wrapNullPayload(payload), new MessageHeaders(_headers));
        return appendCapturedMessage(onUpdateCustomerCustomerEventBindingName, message);
    }

    /**
     * 
     */
    public boolean onUpdateCustomerCustomerEvent(CustomerCreatedFailed payload, CustomerCreatedFailedHeaders headers) {
        log.debug("Capturing message to topic: {}", onUpdateCustomerCustomerEventBindingName);
        var _headers = new CustomerCreatedFailedHeaders();
        if (headers != null) {
            _headers.putAll(headers);
        }
        processRuntimeHeaders(payload, _headers, CustomerCreatedFailedHeaders._runtimeheaders);
        _headers.remove("kafka_messageKey", null);
        Message message = MessageBuilder.createMessage(wrapNullPayload(payload), new MessageHeaders(_headers));
        return appendCapturedMessage(onUpdateCustomerCustomerEventBindingName, message);
    }

    /**
     * 
     */
    public boolean onUpdateCustomerCustomerUpdated(CustomerDeleted payload, CustomerDeletedHeaders headers) {
        log.debug("Capturing message to topic: {}", onUpdateCustomerCustomerUpdatedBindingName);
        var _headers = new CustomerDeletedHeaders();
        if (headers != null) {
            _headers.putAll(headers);
        }
        processRuntimeHeaders(payload, _headers, CustomerDeletedHeaders._runtimeheaders);
        _headers.remove("kafka_messageKey", null);
        Message message = MessageBuilder.createMessage(wrapNullPayload(payload), new MessageHeaders(_headers));
        return appendCapturedMessage(onUpdateCustomerCustomerUpdatedBindingName, message);
    }

    /**
     * 
     */
    public boolean onUpdateCustomerCustomerUpdated(CustomerEvent payload, CustomerEventHeaders headers) {
        log.debug("Capturing message to topic: {}", onUpdateCustomerCustomerUpdatedBindingName);
        var _headers = new CustomerEventHeaders();
        if (headers != null) {
            _headers.putAll(headers);
        }
        processRuntimeHeaders(payload, _headers, CustomerEventHeaders._runtimeheaders);
        _headers.remove("kafka_messageKey", null);
        Message message = MessageBuilder.createMessage(wrapNullPayload(payload), new MessageHeaders(_headers));
        return appendCapturedMessage(onUpdateCustomerCustomerUpdatedBindingName, message);
    }

    /**
     * 
     */
    public boolean onUpdateCustomerCustomerUpdated(CustomerUpdated payload, CustomerUpdatedHeaders headers) {
        log.debug("Capturing message to topic: {}", onUpdateCustomerCustomerUpdatedBindingName);
        var _headers = new CustomerUpdatedHeaders();
        if (headers != null) {
            _headers.putAll(headers);
        }
        processRuntimeHeaders(payload, _headers, CustomerUpdatedHeaders._runtimeheaders);
        _headers.remove("kafka_messageKey", null);
        Message message = MessageBuilder.createMessage(wrapNullPayload(payload), new MessageHeaders(_headers));
        return appendCapturedMessage(onUpdateCustomerCustomerUpdatedBindingName, message);
    }

    /**
     * 
     */
    public boolean onUpdateCustomerCustomerUpdated(CustomerCreated payload, CustomerCreatedHeaders headers) {
        log.debug("Capturing message to topic: {}", onUpdateCustomerCustomerUpdatedBindingName);
        var _headers = new CustomerCreatedHeaders();
        if (headers != null) {
            _headers.putAll(headers);
        }
        processRuntimeHeaders(payload, _headers, CustomerCreatedHeaders._runtimeheaders);
        _headers.remove("kafka_messageKey", null);
        Message message = MessageBuilder.createMessage(wrapNullPayload(payload), new MessageHeaders(_headers));
        return appendCapturedMessage(onUpdateCustomerCustomerUpdatedBindingName, message);
    }

    /**
     * 
     */
    public boolean onUpdateCustomerCustomerUpdated(CustomerCreatedFailed payload, CustomerCreatedFailedHeaders headers) {
        log.debug("Capturing message to topic: {}", onUpdateCustomerCustomerUpdatedBindingName);
        var _headers = new CustomerCreatedFailedHeaders();
        if (headers != null) {
            _headers.putAll(headers);
        }
        processRuntimeHeaders(payload, _headers, CustomerCreatedFailedHeaders._runtimeheaders);
        _headers.remove("kafka_messageKey", null);
        Message message = MessageBuilder.createMessage(wrapNullPayload(payload), new MessageHeaders(_headers));
        return appendCapturedMessage(onUpdateCustomerCustomerUpdatedBindingName, message);
    }

    /**
     * 
     */
    public boolean onDeleteCustomerCustomerDeleted(CustomerDeleted payload, CustomerDeletedHeaders headers) {
        log.debug("Capturing message to topic: {}", onDeleteCustomerCustomerDeletedBindingName);
        var _headers = new CustomerDeletedHeaders();
        if (headers != null) {
            _headers.putAll(headers);
        }
        processRuntimeHeaders(payload, _headers, CustomerDeletedHeaders._runtimeheaders);
        _headers.remove("kafka_messageKey", null);
        Message message = MessageBuilder.createMessage(wrapNullPayload(payload), new MessageHeaders(_headers));
        return appendCapturedMessage(onDeleteCustomerCustomerDeletedBindingName, message);
    }

    /**
     * 
     */
    public boolean onDeleteCustomerCustomerDeleted(CustomerEvent payload, CustomerEventHeaders headers) {
        log.debug("Capturing message to topic: {}", onDeleteCustomerCustomerDeletedBindingName);
        var _headers = new CustomerEventHeaders();
        if (headers != null) {
            _headers.putAll(headers);
        }
        processRuntimeHeaders(payload, _headers, CustomerEventHeaders._runtimeheaders);
        _headers.remove("kafka_messageKey", null);
        Message message = MessageBuilder.createMessage(wrapNullPayload(payload), new MessageHeaders(_headers));
        return appendCapturedMessage(onDeleteCustomerCustomerDeletedBindingName, message);
    }

    /**
     * 
     */
    public boolean onDeleteCustomerCustomerDeleted(CustomerUpdated payload, CustomerUpdatedHeaders headers) {
        log.debug("Capturing message to topic: {}", onDeleteCustomerCustomerDeletedBindingName);
        var _headers = new CustomerUpdatedHeaders();
        if (headers != null) {
            _headers.putAll(headers);
        }
        processRuntimeHeaders(payload, _headers, CustomerUpdatedHeaders._runtimeheaders);
        _headers.remove("kafka_messageKey", null);
        Message message = MessageBuilder.createMessage(wrapNullPayload(payload), new MessageHeaders(_headers));
        return appendCapturedMessage(onDeleteCustomerCustomerDeletedBindingName, message);
    }

    /**
     * 
     */
    public boolean onDeleteCustomerCustomerDeleted(CustomerCreated payload, CustomerCreatedHeaders headers) {
        log.debug("Capturing message to topic: {}", onDeleteCustomerCustomerDeletedBindingName);
        var _headers = new CustomerCreatedHeaders();
        if (headers != null) {
            _headers.putAll(headers);
        }
        processRuntimeHeaders(payload, _headers, CustomerCreatedHeaders._runtimeheaders);
        _headers.remove("kafka_messageKey", null);
        Message message = MessageBuilder.createMessage(wrapNullPayload(payload), new MessageHeaders(_headers));
        return appendCapturedMessage(onDeleteCustomerCustomerDeletedBindingName, message);
    }

    /**
     * 
     */
    public boolean onDeleteCustomerCustomerDeleted(CustomerCreatedFailed payload, CustomerCreatedFailedHeaders headers) {
        log.debug("Capturing message to topic: {}", onDeleteCustomerCustomerDeletedBindingName);
        var _headers = new CustomerCreatedFailedHeaders();
        if (headers != null) {
            _headers.putAll(headers);
        }
        processRuntimeHeaders(payload, _headers, CustomerCreatedFailedHeaders._runtimeheaders);
        _headers.remove("kafka_messageKey", null);
        Message message = MessageBuilder.createMessage(wrapNullPayload(payload), new MessageHeaders(_headers));
        return appendCapturedMessage(onDeleteCustomerCustomerDeletedBindingName, message);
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
    private final org.springframework.expression.ExpressionParser parser = new org.springframework.expression.spel.standard.SpelExpressionParser();
    protected void processRuntimeHeaders(Object payload, Map<String, Object> headers,
            Map<String, String> runtimeHeaders) {
        if (runtimeHeaders == null || runtimeHeaders.isEmpty()) {
            return;
        }
        if (headers == null) {
            headers = new java.util.HashMap<>();
        }

        var context = new org.springframework.expression.spel.support.StandardEvaluationContext(payload);

        for (Map.Entry<String, String> runtimeHeader : runtimeHeaders.entrySet()) {
            String name = runtimeHeader.getKey();
            if (headers.containsKey(name)) {
                continue;
            }
            String location = runtimeHeader.getValue().replace("$message.payload", "").trim();
            if (location.startsWith("#{") && location.endsWith("}")) {
                var expression = location.substring(2, location.length() - 1);
                var value = parser.parseExpression(expression).getValue(context);
                headers.put(name, value);
                continue;
            }
            if (location.startsWith("$")) {
                var suppliedValue = getSuppliedValue(location.substring(1));
                if (suppliedValue != null) {
                    headers.put(name, suppliedValue.orElse(null));
                }
                continue;
            }
            if (location.startsWith("#/")) {
                var expression = location.substring(2);
                try {
                    var parts = java.util.Arrays.asList(expression.split("/"));
                    var value = payload;
                    for (String part : parts) {
                        if (value != null) {
                            var pd = new java.beans.PropertyDescriptor(part, value.getClass());
                            if (pd != null && pd.getReadMethod() != null) {
                                value = pd.getReadMethod().invoke(value);
                            }
                            else {
                                log.error("Unable to find property for: {} in class: {}", parts, payload.getClass());
                            }
                        }
                    }
                    headers.put(name, value);
                }
                catch (java.beans.IntrospectionException | java.lang.reflect.InvocationTargetException
                        | IllegalAccessException e) {
                    throw new RuntimeException(e);
                }
            }
        }
    }

	protected java.util.Optional<Object> getSuppliedValue(String supplierBeanKey) {
		try {
			var supplier = applicationContext.getBean(supplierBeanKey);
			if (supplier instanceof java.util.function.Supplier) {
				return java.util.Optional.ofNullable(((java.util.function.Supplier) supplier).get());
			}
		}
		catch (org.springframework.beans.factory.NoSuchBeanDefinitionException e) {
			log.warn("Unable to find supplier bean: {}", supplierBeanKey);
		}
		return null;
	}
}
