package io.example.api.model;
import io.example.api.model.CustomerEventsChannel;

public class CustomerDeleted implements CustomerEventsChannel {
  private String id;
  private String customerId;

  public String getId() { return this.id; }
  public void setId(String id) { this.id = id; }

  public String getCustomerId() { return this.customerId; }
  public void setCustomerId(String customerId) { this.customerId = customerId; }
}