package io.example.playground;

import io.example.playground.producer.DefaultServiceEventsProducer;
import io.example.shoppingcart.avro.CartItem;
import io.example.shoppingcart.avro.Money;
import io.example.shoppingcart.avro.ShoppingCartCreated;
import io.example.shoppingcart.avro.ShoppingCartItemAdded;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** REST trigger: publishes events through the generated producer (provider side). */
@RestController
@RequestMapping("/carts/{customerId}")
public class ShoppingCartController {

    record NewItem(String sku, int quantity, double price) {}

    private final DefaultServiceEventsProducer producer;

    public ShoppingCartController(DefaultServiceEventsProducer producer) {
        this.producer = producer;
    }

    @PostMapping
    public void create(@PathVariable String customerId) {
        producer.onShoppingCartCreated(new ShoppingCartCreated(customerId),
                new DefaultServiceEventsProducer.ShoppingCartCreatedHeaders().source("playground"));
    }

    @PostMapping("/items")
    public void addItem(@PathVariable String customerId, @RequestBody NewItem item) {
        producer.onShoppingCartItemAdded(new ShoppingCartItemAdded(customerId,
                new CartItem(item.sku(), item.quantity(), new Money(item.price(), "EUR"))));
    }
}
