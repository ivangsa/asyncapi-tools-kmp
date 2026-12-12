package io.example.api.model;
import io.example.api.model.AddressType;

public class Address {
  private String street;
  private String city;
  private String state;
  private String zip;
  private AddressType type;

  /**
   * street javadoc comment
   */
  public String getStreet() { return this.street; }
  public void setStreet(String street) { this.street = street; }

  /**
   * city javadoc comment
   */
  public String getCity() { return this.city; }
  public void setCity(String city) { this.city = city; }

  /**
   * state javadoc comment
   */
  public String getState() { return this.state; }
  public void setState(String state) { this.state = state; }

  /**
   * zip javadoc comment
   */
  public String getZip() { return this.zip; }
  public void setZip(String zip) { this.zip = zip; }

  public AddressType getType() { return this.type; }
  public void setType(AddressType type) { this.type = type; }
}