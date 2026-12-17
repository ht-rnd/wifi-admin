export const WIFI_BANDS = ['BAND_2_4_GHZ', 'BAND_5_GHZ'] as const;
export type WifiBand = (typeof WIFI_BANDS)[number];

export const ENCRYPTION_TYPES = ['OPEN', 'WEP', 'WPA_PSK', 'WPA2_PSK', 'WPA3_SAE', 'WPA2_ENTERPRISE'] as const;
export type EncryptionType = (typeof ENCRYPTION_TYPES)[number];

export interface WifiConfiguration {
  cpeId: string;
  wifiBand: WifiBand;
  ssid: string;
  encryptionType?: EncryptionType;
  password?: string;
}

export interface ErrorBody {
  message: string;
  code: string;
}

export interface Credentials {
  username: string;
  password: string;
}

export const WIFI_BAND_LABELS: Record<WifiBand, string> = {
  BAND_2_4_GHZ: '2,4 GHz',
  BAND_5_GHZ: '5 GHz',
};

export const ENCRYPTION_TYPE_LABELS: Record<EncryptionType, string> = {
  OPEN: 'Otvorena mreža (bez lozinke)',
  WEP: 'WEP (zastarjelo)',
  WPA_PSK: 'WPA-PSK',
  WPA2_PSK: 'WPA2-PSK',
  WPA3_SAE: 'WPA3-SAE',
  WPA2_ENTERPRISE: 'WPA2-Enterprise',
};
