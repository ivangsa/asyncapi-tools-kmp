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
@jakarta.annotation.Generated(value = "asyncapi-generator:spring-kafka")@org.springframework.aot.generate.Generated
public class InMemoryDefaultServiceCommandsProducer implements DefaultServiceCommandsProducer {

    protected Logger log = LoggerFactory.getLogger(getClass());

    protected ApplicationContext applicationContext;
    public InMemoryDefaultServiceCommandsProducer withApplicationContext(ApplicationContext applicationContext) {
        this.applicationContext = applicationContext;
        return this;
    }

    public String createCustomerBindingName = "app-create-customer-x";

    public EnvelopeWrapper envelopeWrapper;
    public void setEnvelopeWrapper(EnvelopeWrapper envelopeWrapper) {
        this.envelopeWrapper = envelopeWrapper;
    }

    protected Map<String, List<Message>> capturedMessages = new HashMap<>();
    public Map<String, List<Message>> getCapturedMessages() {
        return capturedMessages;
    }
    public List<Message> getCreateCustomerCapturedMessages() {
        return getCapturedMessages(createCustomerBindingName);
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
    public boolean createCustomer(CustomerInput payload, CustomerInputHeaders headers) {
        log.debug("Capturing message to topic: {}", createCustomerBindingName);
        var _headers = new CustomerInputHeaders();
        if (headers != null) {
            _headers.putAll(headers);
        }
        processRuntimeHeaders(payload, _headers, CustomerInputHeaders._runtimeheaders);
        _headers.remove("kafka_messageKey", null);
        Message message = MessageBuilder.createMessage(wrapNullPayload(payload), new MessageHeaders(_headers));
        return appendCapturedMessage(createCustomerBindingName, message);
    }


    protected Object wrap(Object payload) {
        if(envelopeWrapper != null) {
            return envelopeWrapper.wrap(payload);
        }
        return payload;
    }

    public interface EnvelopeWrapper {
        public Object wrap(Object payload);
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
