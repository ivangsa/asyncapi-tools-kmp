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
@Component("DefaultDefaultServiceCommandsProducer")
@jakarta.annotation.Generated(value = "asyncapi-generator:spring-kafka")
public class DefaultDefaultServiceCommandsProducer implements DefaultServiceCommandsProducer {

    protected Logger log = LoggerFactory.getLogger(getClass());

    protected final KafkaTemplate kafkaTemplate;
    protected final ApplicationContext applicationContext;
    @Value("${app.kafka.topics.customer-commands-channel.topic:customer-commands-channel}")
    public String customerCommandsChannelTopicName;
    @Value("${app.kafka.topics.customer-commands-channel.timeout:10}")
    public int customerCommandsChannelTimeout = 10;


    public DefaultDefaultServiceCommandsProducer(KafkaTemplate kafkaTemplate, ApplicationContext applicationContext) {
        this.kafkaTemplate = kafkaTemplate;
        this.applicationContext = applicationContext;
    }


    /**
     * 
     */
    public boolean createCustomer(CustomerInput payload, CustomerInputHeaders headers) {
        log.debug("Sending message to topic: {}", customerCommandsChannelTopicName);
        var _headers = new CustomerInputHeaders();
        if (headers != null) {
            _headers.putAll(headers);
        }
        processRuntimeHeaders(payload, _headers, CustomerInputHeaders._runtimeheaders);
        _headers.remove("kafka_messageKey", null);
        Message message = MessageBuilder.createMessage(wrapNullPayload(payload), new MessageHeaders(_headers));
        return sendMessage(customerCommandsChannelTopicName, message, customerCommandsChannelTimeout);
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
