package hr.telekom.wifi_admin.application.sync;
import hr.telekom.wifi_admin.domain.enums.CpeSyncStatus;

public record CpeSyncResult(
        String cpeId,
        CpeSyncStatus status,
        String errorMessage,
        long durationMs
) {
    public static CpeSyncResult success(String cpeId, long durationMs) {
        return new CpeSyncResult(cpeId, CpeSyncStatus.SUCCESS, null, durationMs);
    }

    public static CpeSyncResult notFound(String cpeId, String errorMessage, long durationMs) {
        return new CpeSyncResult(cpeId, CpeSyncStatus.NOT_FOUND, errorMessage, durationMs);
    }

    public static CpeSyncResult failed(String cpeId, String errorMessage, long durationMs) {
        return new CpeSyncResult(cpeId, CpeSyncStatus.FAILED, errorMessage, durationMs);
    }
}
