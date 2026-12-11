package io.example.api.producer;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import org.apache.kafka.clients.producer.ProducerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.context.ApplicationContext;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageHeaders;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.stereotype.Component;

import io.example.api.model.*;

/**
 * 
 */
@Component("DefaultDefaultServiceEventsProducer")
@jakarta.annotation.Generated(value = "asyncapi-generator:spring-kafka")
public class DefaultDefaultServiceEventsProducer implements DefaultServiceEventsProducer {

    protected Logger log = LoggerFactory.getLogger(getClass());

    protected final KafkaTemplate kafkaTemplate;
    protected final ApplicationContext applicationContext;
    @Value("${app.kafka.topics.customer-events-channel.topic:customer-events-channel}")
    public String customerEventsChannelTopicName;
    @Value("${app.kafka.topics.customer-events-channel.timeout:10}")
    public int customerEventsChannelTimeout = 10;


    public DefaultDefaultServiceEventsProducer(KafkaTemplate kafkaTemplate, ApplicationContext applicationContext) {
        this.kafkaTemplate = kafkaTemplate;
        this.applicationContext = applicationContext;
    }


    /**
     * 
     */
    public boolean onCreateCustomerCustomerEvent(CustomerDeleted payload, CustomerDeletedHeaders headers) {
        log.debug("Sending message to topic: {}", customerEventsChannelTopicName);
        var _headers = new CustomerDeletedHeaders();
        if (headers != null) {
            _headers.putAll(headers);
        }
        processRuntimeHeaders(payload, _headers, CustomerDeletedHeaders._runtimeheaders);
        _headers.remove("kafka_messageKey", null);
        Message message = MessageBuilder.createMessage(wrapNullPayload(payload), new MessageHeaders(_headers));
        return sendMessage(customerEventsChannelTopicName, message, customerEventsChannelTimeout);
    }

    /**
     * 
     */
    public boolean onCreateCustomerCustomerEvent(CustomerEvent payload, CustomerEventHeaders headers) {
        log.debug("Sending message to topic: {}", customerEventsChannelTopicName);
        var _headers = new CustomerEventHeaders();
        if (headers != null) {
            _headers.putAll(headers);
        }
        processRuntimeHeaders(payload, _headers, CustomerEventHeaders._runtimeheaders);
        _headers.remove("kafka_messageKey", null);
        Message message = MessageBuilder.createMessage(wrapNullPayload(payload), new MessageHeaders(_headers));
        return sendMessage(customerEventsChannelTopicName, message, customerEventsChannelTimeout);
    }

    /**
     * 
     */
    public boolean onCreateCustomerCustomerEvent(CustomerUpdated payload, CustomerUpdatedHeaders headers) {
        log.debug("Sending message to topic: {}", customerEventsChannelTopicName);
        var _headers = new CustomerUpdatedHeaders();
        if (headers != null) {
            _headers.putAll(headers);
        }
        processRuntimeHeaders(payload, _headers, CustomerUpdatedHeaders._runtimeheaders);
        _headers.remove("kafka_messageKey", null);
        Message message = MessageBuilder.createMessage(wrapNullPayload(payload), new MessageHeaders(_headers));
        return sendMessage(customerEventsChannelTopicName, message, customerEventsChannelTimeout);
    }

    /**
     * 
     */
    public boolean onCreateCustomerCustomerEvent(CustomerCreated payload, CustomerCreatedHeaders headers) {
        log.debug("Sending message to topic: {}", customerEventsChannelTopicName);
        var _headers = new CustomerCreatedHeaders();
        if (headers != null) {
            _headers.putAll(headers);
        }
        processRuntimeHeaders(payload, _headers, CustomerCreatedHeaders._runtimeheaders);
        _headers.remove("kafka_messageKey", null);
        Message message = MessageBuilder.createMessage(wrapNullPayload(payload), new MessageHeaders(_headers));
        return sendMessage(customerEventsChannelTopicName, message, customerEventsChannelTimeout);
    }

    /**
     * 
     */
    public boolean onCreateCustomerCustomerEvent(CustomerCreatedFailed payload, CustomerCreatedFailedHeaders headers) {
        log.debug("Sending message to topic: {}", customerEventsChannelTopicName);
        var _headers = new CustomerCreatedFailedHeaders();
        if (headers != null) {
            _headers.putAll(headers);
        }
        processRuntimeHeaders(payload, _headers, CustomerCreatedFailedHeaders._runtimeheaders);
        _headers.remove("kafka_messageKey", null);
        Message message = MessageBuilder.createMessage(wrapNullPayload(payload), new MessageHeaders(_headers));
        return sendMessage(customerEventsChannelTopicName, message, customerEventsChannelTimeout);
    }

    /**
     * 
     */
    public boolean onCreateCustomerCustomerCreated(CustomerDeleted payload, CustomerDeletedHeaders headers) {
        log.debug("Sending message to topic: {}", customerEventsChannelTopicName);
        var _headers = new CustomerDeletedHeaders();
        if (headers != null) {
            _headers.putAll(headers);
        }
        processRuntimeHeaders(payload, _headers, CustomerDeletedHeaders._runtimeheaders);
        _headers.remove("kafka_messageKey", null);
        Message message = MessageBuilder.createMessage(wrapNullPayload(payload), new MessageHeaders(_headers));
        return sendMessage(customerEventsChannelTopicName, message, customerEventsChannelTimeout);
    }

    /**
     * 
     */
    public boolean onCreateCustomerCustomerCreated(CustomerEvent payload, CustomerEventHeaders headers) {
        log.debug("Sending message to topic: {}", customerEventsChannelTopicName);
        var _headers = new CustomerEventHeaders();
        if (headers != null) {
            _headers.putAll(headers);
        }
        processRuntimeHeaders(payload, _headers, CustomerEventHeaders._runtimeheaders);
        _headers.remove("kafka_messageKey", null);
        Message message = MessageBuilder.createMessage(wrapNullPayload(payload), new MessageHeaders(_headers));
        return sendMessage(customerEventsChannelTopicName, message, customerEventsChannelTimeout);
    }

    /**
     * 
     */
    public boolean onCreateCustomerCustomerCreated(CustomerUpdated payload, CustomerUpdatedHeaders headers) {
        log.debug("Sending message to topic: {}", customerEventsChannelTopicName);
        var _headers = new CustomerUpdatedHeaders();
        if (headers != null) {
            _headers.putAll(headers);
        }
        processRuntimeHeaders(payload, _headers, CustomerUpdatedHeaders._runtimeheaders);
        _headers.remove("kafka_messageKey", null);
        Message message = MessageBuilder.createMessage(wrapNullPayload(payload), new MessageHeaders(_headers));
        return sendMessage(customerEventsChannelTopicName, message, customerEventsChannelTimeout);
    }

    /**
     * 
     */
    public boolean onCreateCustomerCustomerCreated(CustomerCreated payload, CustomerCreatedHeaders headers) {
        log.debug("Sending message to topic: {}", customerEventsChannelTopicName);
        var _headers = new CustomerCreatedHeaders();
        if (headers != null) {
            _headers.putAll(headers);
        }
        processRuntimeHeaders(payload, _headers, CustomerCreatedHeaders._runtimeheaders);
        _headers.remove("kafka_messageKey", null);
        Message message = MessageBuilder.createMessage(wrapNullPayload(payload), new MessageHeaders(_headers));
        return sendMessage(customerEventsChannelTopicName, message, customerEventsChannelTimeout);
    }

    /**
     * 
     */
    public boolean onCreateCustomerCustomerCreated(CustomerCreatedFailed payload, CustomerCreatedFailedHeaders headers) {
        log.debug("Sending message to topic: {}", customerEventsChannelTopicName);
        var _headers = new CustomerCreatedFailedHeaders();
        if (headers != null) {
            _headers.putAll(headers);
        }
        processRuntimeHeaders(payload, _headers, CustomerCreatedFailedHeaders._runtimeheaders);
        _headers.remove("kafka_messageKey", null);
        Message message = MessageBuilder.createMessage(wrapNullPayload(payload), new MessageHeaders(_headers));
        return sendMessage(customerEventsChannelTopicName, message, customerEventsChannelTimeout);
    }

    /**
     * 
     */
    public boolean onCreateCustomerCustomerCreatedFailed(CustomerDeleted payload, CustomerDeletedHeaders headers) {
        log.debug("Sending message to topic: {}", customerEventsChannelTopicName);
        var _headers = new CustomerDeletedHeaders();
        if (headers != null) {
            _headers.putAll(headers);
        }
        processRuntimeHeaders(payload, _headers, CustomerDeletedHeaders._runtimeheaders);
        _headers.remove("kafka_messageKey", null);
        Message message = MessageBuilder.createMessage(wrapNullPayload(payload), new MessageHeaders(_headers));
        return sendMessage(customerEventsChannelTopicName, message, customerEventsChannelTimeout);
    }

    /**
     * 
     */
    public boolean onCreateCustomerCustomerCreatedFailed(CustomerEvent payload, CustomerEventHeaders headers) {
        log.debug("Sending message to topic: {}", customerEventsChannelTopicName);
        var _headers = new CustomerEventHeaders();
        if (headers != null) {
            _headers.putAll(headers);
        }
        processRuntimeHeaders(payload, _headers, CustomerEventHeaders._runtimeheaders);
        _headers.remove("kafka_messageKey", null);
        Message message = MessageBuilder.createMessage(wrapNullPayload(payload), new MessageHeaders(_headers));
        return sendMessage(customerEventsChannelTopicName, message, customerEventsChannelTimeout);
    }

    /**
     * 
     */
    public boolean onCreateCustomerCustomerCreatedFailed(CustomerUpdated payload, CustomerUpdatedHeaders headers) {
        log.debug("Sending message to topic: {}", customerEventsChannelTopicName);
        var _headers = new CustomerUpdatedHeaders();
        if (headers != null) {
            _headers.putAll(headers);
        }
        processRuntimeHeaders(payload, _headers, CustomerUpdatedHeaders._runtimeheaders);
        _headers.remove("kafka_messageKey", null);
        Message message = MessageBuilder.createMessage(wrapNullPayload(payload), new MessageHeaders(_headers));
        return sendMessage(customerEventsChannelTopicName, message, customerEventsChannelTimeout);
    }

    /**
     * 
     */
    public boolean onCreateCustomerCustomerCreatedFailed(CustomerCreated payload, CustomerCreatedHeaders headers) {
        log.debug("Sending message to topic: {}", customerEventsChannelTopicName);
        var _headers = new CustomerCreatedHeaders();
        if (headers != null) {
            _headers.putAll(headers);
        }
        processRuntimeHeaders(payload, _headers, CustomerCreatedHeaders._runtimeheaders);
        _headers.remove("kafka_messageKey", null);
        Message message = MessageBuilder.createMessage(wrapNullPayload(payload), new MessageHeaders(_headers));
        return sendMessage(customerEventsChannelTopicName, message, customerEventsChannelTimeout);
    }

    /**
     * 
     */
    public boolean onCreateCustomerCustomerCreatedFailed(CustomerCreatedFailed payload, CustomerCreatedFailedHeaders headers) {
        log.debug("Sending message to topic: {}", customerEventsChannelTopicName);
        var _headers = new CustomerCreatedFailedHeaders();
        if (headers != null) {
            _headers.putAll(headers);
        }
        processRuntimeHeaders(payload, _headers, CustomerCreatedFailedHeaders._runtimeheaders);
        _headers.remove("kafka_messageKey", null);
        Message message = MessageBuilder.createMessage(wrapNullPayload(payload), new MessageHeaders(_headers));
        return sendMessage(customerEventsChannelTopicName, message, customerEventsChannelTimeout);
    }

    /**
     * 
     */
    public boolean onUpdateCustomerCustomerEvent(CustomerDeleted payload, CustomerDeletedHeaders headers) {
        log.debug("Sending message to topic: {}", customerEventsChannelTopicName);
        var _headers = new CustomerDeletedHeaders();
        if (headers != null) {
            _headers.putAll(headers);
        }
        processRuntimeHeaders(payload, _headers, CustomerDeletedHeaders._runtimeheaders);
        _headers.remove("kafka_messageKey", null);
        Message message = MessageBuilder.createMessage(wrapNullPayload(payload), new MessageHeaders(_headers));
        return sendMessage(customerEventsChannelTopicName, message, customerEventsChannelTimeout);
    }

    /**
     * 
     */
    public boolean onUpdateCustomerCustomerEvent(CustomerEvent payload, CustomerEventHeaders headers) {
        log.debug("Sending message to topic: {}", customerEventsChannelTopicName);
        var _headers = new CustomerEventHeaders();
        if (headers != null) {
            _headers.putAll(headers);
        }
        processRuntimeHeaders(payload, _headers, CustomerEventHeaders._runtimeheaders);
        _headers.remove("kafka_messageKey", null);
        Message message = MessageBuilder.createMessage(wrapNullPayload(payload), new MessageHeaders(_headers));
        return sendMessage(customerEventsChannelTopicName, message, customerEventsChannelTimeout);
    }

    /**
     * 
     */
    public boolean onUpdateCustomerCustomerEvent(CustomerUpdated payload, CustomerUpdatedHeaders headers) {
        log.debug("Sending message to topic: {}", customerEventsChannelTopicName);
        var _headers = new CustomerUpdatedHeaders();
        if (headers != null) {
            _headers.putAll(headers);
        }
        processRuntimeHeaders(payload, _headers, CustomerUpdatedHeaders._runtimeheaders);
        _headers.remove("kafka_messageKey", null);
        Message message = MessageBuilder.createMessage(wrapNullPayload(payload), new MessageHeaders(_headers));
        return sendMessage(customerEventsChannelTopicName, message, customerEventsChannelTimeout);
    }

    /**
     * 
     */
    public boolean onUpdateCustomerCustomerEvent(CustomerCreated payload, CustomerCreatedHeaders headers) {
        log.debug("Sending message to topic: {}", customerEventsChannelTopicName);
        var _headers = new CustomerCreatedHeaders();
        if (headers != null) {
            _headers.putAll(headers);
        }
        processRuntimeHeaders(payload, _headers, CustomerCreatedHeaders._runtimeheaders);
        _headers.remove("kafka_messageKey", null);
        Message message = MessageBuilder.createMessage(wrapNullPayload(payload), new MessageHeaders(_headers));
        return sendMessage(customerEventsChannelTopicName, message, customerEventsChannelTimeout);
    }

    /**
     * 
     */
    public boolean onUpdateCustomerCustomerEvent(CustomerCreatedFailed payload, CustomerCreatedFailedHeaders headers) {
        log.debug("Sending message to topic: {}", customerEventsChannelTopicName);
        var _headers = new CustomerCreatedFailedHeaders();
        if (headers != null) {
            _headers.putAll(headers);
        }
        processRuntimeHeaders(payload, _headers, CustomerCreatedFailedHeaders._runtimeheaders);
        _headers.remove("kafka_messageKey", null);
        Message message = MessageBuilder.createMessage(wrapNullPayload(payload), new MessageHeaders(_headers));
        return sendMessage(customerEventsChannelTopicName, message, customerEventsChannelTimeout);
    }

    /**
     * 
     */
    public boolean onUpdateCustomerCustomerUpdated(CustomerDeleted payload, CustomerDeletedHeaders headers) {
        log.debug("Sending message to topic: {}", customerEventsChannelTopicName);
        var _headers = new CustomerDeletedHeaders();
        if (headers != null) {
            _headers.putAll(headers);
        }
        processRuntimeHeaders(payload, _headers, CustomerDeletedHeaders._runtimeheaders);
        _headers.remove("kafka_messageKey", null);
        Message message = MessageBuilder.createMessage(wrapNullPayload(payload), new MessageHeaders(_headers));
        return sendMessage(customerEventsChannelTopicName, message, customerEventsChannelTimeout);
    }

    /**
     * 
     */
    public boolean onUpdateCustomerCustomerUpdated(CustomerEvent payload, CustomerEventHeaders headers) {
        log.debug("Sending message to topic: {}", customerEventsChannelTopicName);
        var _headers = new CustomerEventHeaders();
        if (headers != null) {
            _headers.putAll(headers);
        }
        processRuntimeHeaders(payload, _headers, CustomerEventHeaders._runtimeheaders);
        _headers.remove("kafka_messageKey", null);
        Message message = MessageBuilder.createMessage(wrapNullPayload(payload), new MessageHeaders(_headers));
        return sendMessage(customerEventsChannelTopicName, message, customerEventsChannelTimeout);
    }

    /**
     * 
     */
    public boolean onUpdateCustomerCustomerUpdated(CustomerUpdated payload, CustomerUpdatedHeaders headers) {
        log.debug("Sending message to topic: {}", customerEventsChannelTopicName);
        var _headers = new CustomerUpdatedHeaders();
        if (headers != null) {
            _headers.putAll(headers);
        }
        processRuntimeHeaders(payload, _headers, CustomerUpdatedHeaders._runtimeheaders);
        _headers.remove("kafka_messageKey", null);
        Message message = MessageBuilder.createMessage(wrapNullPayload(payload), new MessageHeaders(_headers));
        return sendMessage(customerEventsChannelTopicName, message, customerEventsChannelTimeout);
    }

    /**
     * 
     */
    public boolean onUpdateCustomerCustomerUpdated(CustomerCreated payload, CustomerCreatedHeaders headers) {
        log.debug("Sending message to topic: {}", customerEventsChannelTopicName);
        var _headers = new CustomerCreatedHeaders();
        if (headers != null) {
            _headers.putAll(headers);
        }
        processRuntimeHeaders(payload, _headers, CustomerCreatedHeaders._runtimeheaders);
        _headers.remove("kafka_messageKey", null);
        Message message = MessageBuilder.createMessage(wrapNullPayload(payload), new MessageHeaders(_headers));
        return sendMessage(customerEventsChannelTopicName, message, customerEventsChannelTimeout);
    }

    /**
     * 
     */
    public boolean onUpdateCustomerCustomerUpdated(CustomerCreatedFailed payload, CustomerCreatedFailedHeaders headers) {
        log.debug("Sending message to topic: {}", customerEventsChannelTopicName);
        var _headers = new CustomerCreatedFailedHeaders();
        if (headers != null) {
            _headers.putAll(headers);
        }
        processRuntimeHeaders(payload, _headers, CustomerCreatedFailedHeaders._runtimeheaders);
        _headers.remove("kafka_messageKey", null);
        Message message = MessageBuilder.createMessage(wrapNullPayload(payload), new MessageHeaders(_headers));
        return sendMessage(customerEventsChannelTopicName, message, customerEventsChannelTimeout);
    }

    /**
     * 
     */
    public boolean onDeleteCustomerCustomerDeleted(CustomerDeleted payload, CustomerDeletedHeaders headers) {
        log.debug("Sending message to topic: {}", customerEventsChannelTopicName);
        var _headers = new CustomerDeletedHeaders();
        if (headers != null) {
            _headers.putAll(headers);
        }
        processRuntimeHeaders(payload, _headers, CustomerDeletedHeaders._runtimeheaders);
        _headers.remove("kafka_messageKey", null);
        Message message = MessageBuilder.createMessage(wrapNullPayload(payload), new MessageHeaders(_headers));
        return sendMessage(customerEventsChannelTopicName, message, customerEventsChannelTimeout);
    }

    /**
     * 
     */
    public boolean onDeleteCustomerCustomerDeleted(CustomerEvent payload, CustomerEventHeaders headers) {
        log.debug("Sending message to topic: {}", customerEventsChannelTopicName);
        var _headers = new CustomerEventHeaders();
        if (headers != null) {
            _headers.putAll(headers);
        }
        processRuntimeHeaders(payload, _headers, CustomerEventHeaders._runtimeheaders);
        _headers.remove("kafka_messageKey", null);
        Message message = MessageBuilder.createMessage(wrapNullPayload(payload), new MessageHeaders(_headers));
        return sendMessage(customerEventsChannelTopicName, message, customerEventsChannelTimeout);
    }

    /**
     * 
     */
    public boolean onDeleteCustomerCustomerDeleted(CustomerUpdated payload, CustomerUpdatedHeaders headers) {
        log.debug("Sending message to topic: {}", customerEventsChannelTopicName);
        var _headers = new CustomerUpdatedHeaders();
        if (headers != null) {
            _headers.putAll(headers);
        }
        processRuntimeHeaders(payload, _headers, CustomerUpdatedHeaders._runtimeheaders);
        _headers.remove("kafka_messageKey", null);
        Message message = MessageBuilder.createMessage(wrapNullPayload(payload), new MessageHeaders(_headers));
        return sendMessage(customerEventsChannelTopicName, message, customerEventsChannelTimeout);
    }

    /**
     * 
     */
    public boolean onDeleteCustomerCustomerDeleted(CustomerCreated payload, CustomerCreatedHeaders headers) {
        log.debug("Sending message to topic: {}", customerEventsChannelTopicName);
        var _headers = new CustomerCreatedHeaders();
        if (headers != null) {
            _headers.putAll(headers);
        }
        processRuntimeHeaders(payload, _headers, CustomerCreatedHeaders._runtimeheaders);
        _headers.remove("kafka_messageKey", null);
        Message message = MessageBuilder.createMessage(wrapNullPayload(payload), new MessageHeaders(_headers));
        return sendMessage(customerEventsChannelTopicName, message, customerEventsChannelTimeout);
    }

    /**
     * 
     */
    public boolean onDeleteCustomerCustomerDeleted(CustomerCreatedFailed payload, CustomerCreatedFailedHeaders headers) {
        log.debug("Sending message to topic: {}", customerEventsChannelTopicName);
        var _headers = new CustomerCreatedFailedHeaders();
        if (headers != null) {
            _headers.putAll(headers);
        }
        processRuntimeHeaders(payload, _headers, CustomerCreatedFailedHeaders._runtimeheaders);
        _headers.remove("kafka_messageKey", null);
        Message message = MessageBuilder.createMessage(wrapNullPayload(payload), new MessageHeaders(_headers));
        return sendMessage(customerEventsChannelTopicName, message, customerEventsChannelTimeout);
    }



    private boolean sendMessage(String topicName, Message message, int timeout) {
        try {
            var record = kafkaTemplate.getMessageConverter().fromMessage(message, topicName);
            kafkaTemplate.send(record).get(timeout, TimeUnit.SECONDS);
            return true;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt(); // Restore interrupted status
            log.error("Message sending interrupted for topic: {}", topicName, e);
            return false;
        } catch (TimeoutException | ExecutionException e) {
            Throwable cause = (e instanceof ExecutionException) ? e.getCause() : e;
            log.error("Failed to send message to topic {}: {}", topicName, cause.getMessage(), cause);
            throw new RuntimeException("Failed to send message to topic: " + topicName, cause);
        }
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
