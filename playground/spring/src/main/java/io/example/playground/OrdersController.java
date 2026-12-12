package io.example.playground;

import io.example.playground.producer.DefaultServiceEventsProducer;
import io.example.playground.producer.model.OrderCancelled;
import io.example.playground.producer.model.OrderCreated;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** REST trigger: publishes events through the generated producer (provider side). */
@RestController
@RequestMapping("/orders")
public class OrdersController {

    private final DefaultServiceEventsProducer producer;

    public OrdersController(DefaultServiceEventsProducer producer) {
        this.producer = producer;
    }

    @PostMapping
    public OrderCreated create(@RequestBody OrderCreated order) {
        producer.onOrderCreated(order, new DefaultServiceEventsProducer.OrderCreatedHeaders().source("playground"));
        return order;
    }

    @PostMapping("/{orderId}/cancel")
    public OrderCancelled cancel(@PathVariable String orderId, @RequestParam(defaultValue = "customer request") String reason) {
        var event = new OrderCancelled();
        event.setOrderId(orderId);
        event.setReason(reason);
        producer.onOrderCancelled(event);
        return event;
    }
}
