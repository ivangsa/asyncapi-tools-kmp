package io.example.api.model;
import io.example.api.model.AddressInput;

public class CustomerInput {
  private String id;
  private String username;
  private String[] tags;
  private String email;
  private AddressInput[] address;

  public String getId() { return this.id; }
  public void setId(String id) { this.id = id; }

  public String getUsername() { return this.username; }
  public void setUsername(String username) { this.username = username; }

  public String[] getTags() { return this.tags; }
  public void setTags(String[] tags) { this.tags = tags; }

  public String getEmail() { return this.email; }
  public void setEmail(String email) { this.email = email; }

  public AddressInput[] getAddress() { return this.address; }
  public void setAddress(AddressInput[] address) { this.address = address; }
}