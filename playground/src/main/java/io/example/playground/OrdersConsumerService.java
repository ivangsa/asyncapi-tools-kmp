package io.example.playground;

import io.example.playground.consumer.IOrdersConsumerService;
import io.example.playground.consumer.model.OrderCancelled;
import io.example.playground.consumer.model.OrderCreated;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/** Business side of the generated @KafkaListener (client side, own DTOs). */
@Service
public class OrdersConsumerService implements IOrdersConsumerService {

    private static final Logger log = LoggerFactory.getLogger(OrdersConsumerService.class);

    @Override
    public void onOrderCreated(OrderCreated payload, OrderCreatedHeaders headers) {
        log.info("OrderCreated received: orderId={} customerId={} total={} items={} source={}",
                payload.getOrderId(), payload.getCustomerId(), payload.getTotal(),
                payload.getItems() == null ? 0 : payload.getItems().size(), headers.source());
    }

    @Override
    public void onOrderCancelled(OrderCancelled payload, OrderCancelledHeaders headers) {
        log.info("OrderCancelled received: orderId={} reason={}", payload.getOrderId(), payload.getReason());
    }
}
