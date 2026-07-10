package com.ht.wifiadmin.inf.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Nightly platform-sync policy ({@code app.sync.*}). The platform SOAP API has no "list CPEs" operation,
 * so the set of CPE ids to refresh is derived from configuration.
 *
 * @param cron        Spring cron expression for the sync schedule
 * @param zone        time zone used to evaluate the sync schedule
 * @param cpeIdPrefix prefix of the generated CPE ids (e.g. {@code CPE_})
 * @param count       how many CPEs to sync per run — ids are {@code prefix + 001..count}
 */
@ConfigurationProperties(prefix = "app.sync")
public record SyncProperties(String cron, String zone, String cpeIdPrefix, int count) {
}
