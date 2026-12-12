package io.example.api.producer;

@jakarta.annotation.Generated(value = "asyncapi-generator:spring")
public class EventsProducerInMemoryContext {

    private InMemoryDefaultServiceEventsProducer inMemoryDefaultServiceEventsProducer = new InMemoryDefaultServiceEventsProducer();

    public InMemoryDefaultServiceEventsProducer defaultServiceEventsProducer() {
        return inMemoryDefaultServiceEventsProducer;
    }
}
