package io.example.api.model;
import io.example.api.model.Address;
import java.util.List;
public class Customer {
  private String id;
  private String username;
  private String email;
  private List<String> tags;
  private List<Address> addresses;

  public String getId() { return this.id; }
  public void setId(String id) { this.id = id; }

  /**
   * username javadoc comment
   */
  public String getUsername() { return this.username; }
  public void setUsername(String username) { this.username = username; }

  /**
   * email javadoc comment
   */
  public String getEmail() { return this.email; }
  public void setEmail(String email) { this.email = email; }

  public List<String> getTags() { return this.tags; }
  public void setTags(List<String> tags) { this.tags = tags; }

  public List<Address> getAddresses() { return this.addresses; }
  public void setAddresses(List<Address> addresses) { this.addresses = addresses; }
}