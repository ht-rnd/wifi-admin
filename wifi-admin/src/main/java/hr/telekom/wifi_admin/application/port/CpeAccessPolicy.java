package hr.telekom.wifi_admin.application.port;

public interface CpeAccessPolicy {

    void assertCanAccess(String cpeId);
}
