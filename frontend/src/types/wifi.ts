/**
 * Domain types mirroring the backend REST contract
 * (`com.ht.wifiadmin.model.dto.*`).
 */

export const WIFI_BANDS = ["BAND_2_4_GHZ", "BAND_5_GHZ"] as const;
export type WifiBand = (typeof WIFI_BANDS)[number];

export const ENCRYPTION_TYPES = [
  "OPEN",
  "WEP",
  "WPA_PSK",
  "WPA2_PSK",
  "WPA3_SAE",
  "WPA2_ENTERPRISE",
] as const;
export type EncryptionType = (typeof ENCRYPTION_TYPES)[number];

/**
 * Full WiFi configuration — matches the backend `WifiConfigurationDto` used by
 * `GET /2.0/wifi-parameter/{cpeId}` and `PUT /2.0/wifi-parameter`.
 * `encryptionType` may be null (backend treats null as OPEN).
 */
export interface WifiConfiguration {
  cpeId: string;
  wifiBand: WifiBand;
  ssid: string;
  encryptionType: EncryptionType | null;
  password: string | null;
}

/**
 * List row for the table — the shape returned by `GET /2.0/wifi-parameter`.
 *
 * The backend returns summaries: cpeId, band, SSID, encryption type and optional
 * lastSyncedAt. Password is intentionally omitted from the list response.
 */
export interface WifiConfigSummary {
  cpeId: string;
  wifiBand: WifiBand;
  ssid: string;
  encryptionType: EncryptionType | null;
  lastSyncedAt?: string | null; // ISO-8601 instant, if the backend provides it
}

// ---- Display helpers ------------------------------------------------------

export const WIFI_BAND_LABELS: Record<WifiBand, string> = {
  BAND_2_4_GHZ: "2.4 GHz",
  BAND_5_GHZ: "5 GHz",
};

export const ENCRYPTION_LABELS: Record<EncryptionType, string> = {
  OPEN: "Open (no password)",
  WEP: "WEP",
  WPA_PSK: "WPA-PSK",
  WPA2_PSK: "WPA2-PSK",
  WPA3_SAE: "WPA3-SAE",
  WPA2_ENTERPRISE: "WPA2-Enterprise",
};

/** Whether a mode requires a password (mirrors `EncryptionType.requiresPassword()`). */
export function requiresPassword(type: EncryptionType | null): boolean {
  return type != null && type !== "OPEN";
}

/** Whether a mode is a WPA pre-shared key with 8..63 length (mirrors `isPreSharedKey( )`). */
export function isPreSharedKey(type: EncryptionType | null): boolean {
  return type === "WPA_PSK" || type === "WPA2_PSK" || type === "WPA3_SAE";
}

/** Configs older than this (by lastSyncedAt) are considered stale. */
export const FRESHNESS_THRESHOLD_HOURS = 24;

export interface Freshness {
  /** Whether the config is past the freshness threshold. Meaningless when `!known`. */
  stale: boolean;
  /** False when the backend gave us no (valid) timestamp — badge shows a neutral "—". */
  known: boolean;
  /** Human label, e.g. "Synced 2h ago" / "Stale" / "Unknown". */
  label: string;
}

export function computeFreshness(
  lastSyncedAt: string | null | undefined,
  now: number = Date.now(),
): Freshness {
  if (lastSyncedAt == null) return { stale: false, known: false, label: "Unknown" };
  const synced = new Date(lastSyncedAt).getTime();
  if (Number.isNaN(synced)) return { stale: false, known: false, label: "Unknown" };

  const ageMs = now - synced;
  const stale = ageMs > FRESHNESS_THRESHOLD_HOURS * 3_600_000;
  if (stale) return { stale: true, known: true, label: "Stale" };

  const minutes = Math.floor(ageMs / 60_000);
  if (minutes < 1) return { stale: false, known: true, label: "Synced just now" };
  if (minutes < 60) return { stale: false, known: true, label: `Synced ${minutes}m ago` };
  const hours = Math.floor(minutes / 60);
  return { stale: false, known: true, label: `Synced ${hours}h ago` };
}
