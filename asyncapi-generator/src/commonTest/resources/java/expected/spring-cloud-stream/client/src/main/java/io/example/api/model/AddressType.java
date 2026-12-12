package io.example.api.model;


public enum AddressType {
  HOME((String)"HOME"), WORK((String)"WORK");

  private final String value;

  AddressType(String value) {
    this.value = value;
  }

  public String getValue() {
    return value;
  }

  public static AddressType fromValue(String value) {
    for (AddressType e : AddressType.values()) {
      if (e.value.equals(value)) {
        return e;
      }
    }
    throw new IllegalArgumentException("Unexpected value '" + value + "'");
  }

  @Override
  public String toString() {
    return String.valueOf(value);
  }
}