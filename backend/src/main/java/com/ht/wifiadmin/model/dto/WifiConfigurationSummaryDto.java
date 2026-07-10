package com.ht.wifiadmin.model.dto;

import java.time.Instant;

/**
 * Compact list view of a cached CPE configuration — the fields the frontend table/cards need, deliberately
 * <strong>without the password</strong>. Returned by {@code GET /2.0/wifi-parameter}.
 *
 * @param cpeId          the CPE identifier
 * @param wifiBand       the WiFi band
 * @param ssid           the network name
 * @param encryptionType the encryption mode
 * @param lastSyncedAt   when this row was last synced from / confirmed by the platform
 */
public record WifiConfigurationSummaryDto(
        String cpeId,
        WifiBand wifiBand,
        String ssid,
        EncryptionType encryptionType,
        Instant lastSyncedAt
) {
}
