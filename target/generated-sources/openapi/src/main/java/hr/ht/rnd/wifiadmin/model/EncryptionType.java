package hr.ht.rnd.wifiadmin.model;

import java.net.URI;
import java.util.Objects;
import com.fasterxml.jackson.annotation.JsonValue;
import java.time.OffsetDateTime;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import io.swagger.v3.oas.annotations.media.Schema;


import java.util.*;
import jakarta.annotation.Generated;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

/**
 * Način šifriranja bežične mreže.
 */

@Generated(value = "org.openapitools.codegen.languages.SpringCodegen", date = "2026-07-06T12:13:37.663606100+02:00[Europe/Zagreb]", comments = "Generator version: 7.4.0")
public enum EncryptionType {
  
  OPEN("OPEN"),
  
  WEP("WEP"),
  
  WPA_PSK("WPA_PSK"),
  
  WPA2_PSK("WPA2_PSK"),
  
  WPA3_SAE("WPA3_SAE"),
  
  WPA2_ENTERPRISE("WPA2_ENTERPRISE");

  private String value;

  EncryptionType(String value) {
    this.value = value;
  }

  @JsonValue
  public String getValue() {
    return value;
  }

  @Override
  public String toString() {
    return String.valueOf(value);
  }

  @JsonCreator
  public static EncryptionType fromValue(String value) {
    for (EncryptionType b : EncryptionType.values()) {
      if (b.value.equals(value)) {
        return b;
      }
    }
    throw new IllegalArgumentException("Unexpected value '" + value + "'");
  }
}

