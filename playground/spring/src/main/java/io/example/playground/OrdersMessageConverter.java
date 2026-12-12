package io.example.playground;

import io.example.playground.consumer.model.OrderCancelled;
import io.example.playground.consumer.model.OrderCreated;
import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageHeaders;
import org.springframework.messaging.converter.AbstractMessageConverter;
import org.springframework.stereotype.Component;
import org.springframework.util.MimeTypeUtils;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.json.JsonMapper;

/**
 * spring-cloud-stream flavor only: the generated consumer is a {@code Consumer<Message<Object>>} (channel with two
 * messages), so the binder cannot pick the payload class. This converter reads the JSON into the consumer's own DTO
 * whose properties match: the first one with no unknown property. No type header on the wire.
 */
@Component
@Profile("spring-cloud-stream")
public class OrdersMessageConverter extends AbstractMessageConverter {

    private static final List<Class<?>> CONSUMER_TYPES = List.of(OrderCreated.class, OrderCancelled.class);

    private final JsonMapper strict = JsonMapper.builder()
            .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            .build();

    public OrdersMessageConverter() {
        super(MimeTypeUtils.APPLICATION_JSON);
    }

    @Override
    protected boolean supports(Class<?> clazz) {
        return clazz == Object.class;
    }

    @Override
    protected boolean canConvertTo(Object payload, MessageHeaders headers) {
        return false; // outbound: default JSON converter
    }

    @Override
    protected Object convertFromInternal(Message<?> message, Class<?> targetClass, Object conversionHint) {
        if (!(message.getPayload() instanceof byte[] json)) {
            return null;
        }
        for (Class<?> type : CONSUMER_TYPES) {
            try {
                return strict.readValue(json, type);
            } catch (RuntimeException e) {
                // not this message, try the next one
            }
        }
        return null;
    }
}
