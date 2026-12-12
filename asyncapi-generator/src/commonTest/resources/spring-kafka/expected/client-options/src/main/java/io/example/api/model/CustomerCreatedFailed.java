package io.example.api.model;
import io.example.api.model.CustomerEventsChannel;
import io.example.api.model.CustomerInput;
import java.util.List;
public class CustomerCreatedFailed implements CustomerEventsChannel {
  private String id;
  private CustomerInput customerInput;
  private String error;

  public String getId() { return this.id; }
  public void setId(String id) { this.id = id; }

  public CustomerInput getCustomerInput() { return this.customerInput; }
  public void setCustomerInput(CustomerInput customerInput) { this.customerInput = customerInput; }

  public String getError() { return this.error; }
  public void setError(String error) { this.error = error; }
}