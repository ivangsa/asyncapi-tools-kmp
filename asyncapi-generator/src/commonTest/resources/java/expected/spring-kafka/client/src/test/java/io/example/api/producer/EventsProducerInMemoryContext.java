package io.example.api.producer;

@jakarta.annotation.Generated(value = "asyncapi-generator:java")
public class EventsProducerInMemoryContext {

    private InMemoryDefaultServiceCommandsProducer inMemoryDefaultServiceCommandsProducer = new InMemoryDefaultServiceCommandsProducer();

    public InMemoryDefaultServiceCommandsProducer defaultServiceCommandsProducer() {
        return inMemoryDefaultServiceCommandsProducer;
    }
}
