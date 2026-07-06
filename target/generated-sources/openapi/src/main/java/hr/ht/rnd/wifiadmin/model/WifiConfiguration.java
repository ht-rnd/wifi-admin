package hr.ht.rnd.wifiadmin.model;

import java.net.URI;
import java.util.Objects;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import hr.ht.rnd.wifiadmin.model.EncryptionType;
import hr.ht.rnd.wifiadmin.model.WifiBand;
import java.time.OffsetDateTime;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import io.swagger.v3.oas.annotations.media.Schema;


import java.util.*;
import jakarta.annotation.Generated;

/**
 * WifiConfiguration
 */

@Generated(value = "org.openapitools.codegen.languages.SpringCodegen", date = "2026-07-06T12:13:37.663606100+02:00[Europe/Zagreb]", comments = "Generator version: 7.4.0")
public class WifiConfiguration {

  private String cpeId;

  private WifiBand wifiBand;

  private String ssid;

  private EncryptionType encryptionType;

  private String password = null;

  public WifiConfiguration() {
    super();
  }

  /**
   * Constructor with only required parameters
   */
  public WifiConfiguration(String cpeId, WifiBand wifiBand, String ssid) {
    this.cpeId = cpeId;
    this.wifiBand = wifiBand;
    this.ssid = ssid;
  }

  public WifiConfiguration cpeId(String cpeId) {
    this.cpeId = cpeId;
    return this;
  }

  /**
   * Identifikator CPE uređaja.
   * @return cpeId
  */
  @NotNull 
  @Schema(name = "cpeId", description = "Identifikator CPE uređaja.", requiredMode = Schema.RequiredMode.REQUIRED)
  @JsonProperty("cpeId")
  public String getCpeId() {
    return cpeId;
  }

  public void setCpeId(String cpeId) {
    this.cpeId = cpeId;
  }

  public WifiConfiguration wifiBand(WifiBand wifiBand) {
    this.wifiBand = wifiBand;
    return this;
  }

  /**
   * Get wifiBand
   * @return wifiBand
  */
  @NotNull @Valid 
  @Schema(name = "wifiBand", requiredMode = Schema.RequiredMode.REQUIRED)
  @JsonProperty("wifiBand")
  public WifiBand getWifiBand() {
    return wifiBand;
  }

  public void setWifiBand(WifiBand wifiBand) {
    this.wifiBand = wifiBand;
  }

  public WifiConfiguration ssid(String ssid) {
    this.ssid = ssid;
    return this;
  }

  /**
   * Naziv bežične mreže (SSID).
   * @return ssid
  */
  @NotNull 
  @Schema(name = "ssid", description = "Naziv bežične mreže (SSID).", requiredMode = Schema.RequiredMode.REQUIRED)
  @JsonProperty("ssid")
  public String getSsid() {
    return ssid;
  }

  public void setSsid(String ssid) {
    this.ssid = ssid;
  }

  public WifiConfiguration encryptionType(EncryptionType encryptionType) {
    this.encryptionType = encryptionType;
    return this;
  }

  /**
   * Get encryptionType
   * @return encryptionType
  */
  @Valid 
  @Schema(name = "encryptionType", requiredMode = Schema.RequiredMode.NOT_REQUIRED)
  @JsonProperty("encryptionType")
  public EncryptionType getEncryptionType() {
    return encryptionType;
  }

  public void setEncryptionType(EncryptionType encryptionType) {
    this.encryptionType = encryptionType;
  }

  public WifiConfiguration password(String password) {
    this.password = password;
    return this;
  }

  /**
   * Opcionalno; očekivano kada šifriranje zahtijeva lozinku (npr. WPA2_PSK). Za OPEN obično nije potrebno. 
   * @return password
  */
  
  @Schema(name = "password", description = "Opcionalno; očekivano kada šifriranje zahtijeva lozinku (npr. WPA2_PSK). Za OPEN obično nije potrebno. ", requiredMode = Schema.RequiredMode.NOT_REQUIRED)
  @JsonProperty("password")
  public String getPassword() {
    return password;
  }

  public void setPassword(String password) {
    this.password = password;
  }

  @Override
  public boolean equals(Object o) {
    if (this == o) {
      return true;
    }
    if (o == null || getClass() != o.getClass()) {
      return false;
    }
    WifiConfiguration wifiConfiguration = (WifiConfiguration) o;
    return Objects.equals(this.cpeId, wifiConfiguration.cpeId) &&
        Objects.equals(this.wifiBand, wifiConfiguration.wifiBand) &&
        Objects.equals(this.ssid, wifiConfiguration.ssid) &&
        Objects.equals(this.encryptionType, wifiConfiguration.encryptionType) &&
        Objects.equals(this.password, wifiConfiguration.password);
  }

  @Override
  public int hashCode() {
    return Objects.hash(cpeId, wifiBand, ssid, encryptionType, password);
  }

  @Override
  public String toString() {
    StringBuilder sb = new StringBuilder();
    sb.append("class WifiConfiguration {\n");
    sb.append("    cpeId: ").append(toIndentedString(cpeId)).append("\n");
    sb.append("    wifiBand: ").append(toIndentedString(wifiBand)).append("\n");
    sb.append("    ssid: ").append(toIndentedString(ssid)).append("\n");
    sb.append("    encryptionType: ").append(toIndentedString(encryptionType)).append("\n");
    sb.append("    password: ").append(toIndentedString(password)).append("\n");
    sb.append("}");
    return sb.toString();
  }

  /**
   * Convert the given object to string with each line indented by 4 spaces
   * (except the first line).
   */
  private String toIndentedString(Object o) {
    if (o == null) {
      return "null";
    }
    return o.toString().replace("\n", "\n    ");
  }
}

