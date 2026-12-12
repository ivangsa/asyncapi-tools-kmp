package io.example.api.model;
import io.example.api.model.CustomerDeleted;
import io.example.api.model.CustomerEvent;
import io.example.api.model.CustomerUpdated;
import io.example.api.model.CustomerCreated;
import io.example.api.model.CustomerCreatedFailed;
import java.util.List;
/**
 * CustomerEventsChannel represents a union of types: CustomerDeleted, CustomerEvent, CustomerUpdated, CustomerCreated, CustomerCreatedFailed
 */
public interface CustomerEventsChannel {
  
}