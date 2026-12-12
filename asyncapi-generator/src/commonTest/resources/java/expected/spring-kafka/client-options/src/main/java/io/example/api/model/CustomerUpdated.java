package io.example.api.model;
import io.example.api.model.CustomerEventsChannel;
import io.example.api.model.Customer;
import java.util.List;
public class CustomerUpdated implements CustomerEventsChannel {
  private String id;
  private String customerId;
  private Customer customer;

  public String getId() { return this.id; }
  public void setId(String id) { this.id = id; }

  public String getCustomerId() { return this.customerId; }
  public void setCustomerId(String customerId) { this.customerId = customerId; }

  public Customer getCustomer() { return this.customer; }
  public void setCustomer(Customer customer) { this.customer = customer; }
}