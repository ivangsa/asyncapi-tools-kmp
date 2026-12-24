package io.example.playground;

import io.example.playground.consumer.IShoppingCartConsumerService;
import io.example.shoppingcart.avro.ShoppingCartCreated;
import io.example.shoppingcart.avro.ShoppingCartItemAdded;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/** Business side of the generated consumer (client side). */
@Service
public class ShoppingCartConsumerService implements IShoppingCartConsumerService {

    private static final Logger log = LoggerFactory.getLogger(ShoppingCartConsumerService.class);

    @Override
    public void onShoppingCartCreated(ShoppingCartCreated payload, ShoppingCartCreatedHeaders headers) {
        log.info("ShoppingCartCreated received: customerId={} source={}", payload.getCustomerId(), headers.source());
    }

    @Override
    public void onShoppingCartItemAdded(ShoppingCartItemAdded payload, ShoppingCartItemAddedHeaders headers) {
        log.info("ShoppingCartItemAdded received: customerId={} item={}", payload.getCustomerId(), payload.getItem());
    }
}
