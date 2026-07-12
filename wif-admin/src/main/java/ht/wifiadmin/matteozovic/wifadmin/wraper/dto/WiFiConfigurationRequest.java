package ht.wifiadmin.matteozovic.wifadmin.wraper.dto;



import ht.wifiadmin.matteozovic.wifadmin.wraper.dto.constant.*;
import ht.wifiadmin.matteozovic.wifadmin.wraper.dto.constant.Encryption;
import ht.wifiadmin.matteozovic.wifadmin.wraper.dto.constant.WiFiBand;
import jakarta.validation.constraints.*;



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
