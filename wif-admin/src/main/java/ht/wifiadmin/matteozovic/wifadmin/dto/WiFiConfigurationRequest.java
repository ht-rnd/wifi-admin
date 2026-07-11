package ht.wifiadmin.matteozovic.wifadmin.dto;



import ht.wifiadmin.matteozovic.wifadmin.dto.constant.*;
import jakarta.validation.constraints.*;
import local.wifi_admin.platform.v1.EncryptionType;
import local.wifi_admin.platform.v1.WifiBandType;


public record WiFiConfigurationRequest(
        @NotBlank(message="cpeId is required")
        String cpeId,
        @NotNull(message="wifiBand is required")
        WiFiBand wifiBand,
        @NotBlank(message="ssid is required")
        String ssid,

        Encryption encryptionType,

        String password) {
        @AssertTrue(message = "password is required for secured encryption types")
        public boolean isPasswordValid() {
                if(encryptionType==null)
                {
                        return true;
                }
                boolean passwordRequired=switch (encryptionType){
                        case OPEN -> false;
                        default -> true;
                };
                return !passwordRequired||(password!=null&&!password.isBlank());
        }

}
