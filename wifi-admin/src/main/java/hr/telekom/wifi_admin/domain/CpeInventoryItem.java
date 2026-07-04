package hr.telekom.wifi_admin.domain;

public record CpeInventoryItem(
        String cpeId,
        boolean enabled,
        int syncPriority
) {
}
