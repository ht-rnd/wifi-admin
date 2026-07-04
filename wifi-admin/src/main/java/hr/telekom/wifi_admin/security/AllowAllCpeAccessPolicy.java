package hr.telekom.wifi_admin.security;

import hr.telekom.wifi_admin.application.port.CpeAccessPolicy;
import org.springframework.stereotype.Component;

@Component
public class AllowAllCpeAccessPolicy implements CpeAccessPolicy {

    @Override
    public void assertCanAccess(String cpeId) {
        // Production implementation should validate authenticated customer ownership against CRM/BSS inventory.
    }
}
