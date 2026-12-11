package io.example.api.producer;

@jakarta.annotation.Generated(value = "asyncapi-generator:spring-kafka")
public class EventsProducerInMemoryContext {


    private InMemoryDefaultServiceCommandsProducer inMemoryDefaultServiceCommandsProducer = new InMemoryDefaultServiceCommandsProducer();

    public InMemoryDefaultServiceCommandsProducer defaultServiceCommandsProducer() {
        return inMemoryDefaultServiceCommandsProducer;
    }
}
