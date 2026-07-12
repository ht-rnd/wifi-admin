package hr.ht.rnd.wifiadmin.api;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record WifiConfiguration(
        @NotBlank String cpeId,
        @NotNull WifiBand wifiBand,
        @NotBlank String ssid,
        EncryptionType encryptionType,
        String password) {

    public EncryptionType effectiveEncryptionType() {
        return encryptionType == null ? EncryptionType.OPEN : encryptionType;
    }

    @JsonIgnore
    @AssertTrue(message = "password is required for encrypted networks and must be absent for OPEN networks")
    public boolean isPasswordValid() {
        return effectiveEncryptionType() == EncryptionType.OPEN
                ? password == null || password.isBlank()
                : password != null && !password.isBlank();
    }
}
