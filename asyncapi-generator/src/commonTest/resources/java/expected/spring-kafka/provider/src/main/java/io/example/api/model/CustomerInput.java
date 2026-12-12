package io.example.api.model;
import io.example.api.model.AddressInput;
import java.util.List;
public class CustomerInput {
  private String id;
  private String username;
  private List<String> tags;
  private String email;
  private List<AddressInput> address;

  public String getId() { return this.id; }
  public void setId(String id) { this.id = id; }

  public String getUsername() { return this.username; }
  public void setUsername(String username) { this.username = username; }

  public List<String> getTags() { return this.tags; }
  public void setTags(List<String> tags) { this.tags = tags; }

  public String getEmail() { return this.email; }
  public void setEmail(String email) { this.email = email; }

  public List<AddressInput> getAddress() { return this.address; }
  public void setAddress(List<AddressInput> address) { this.address = address; }
}