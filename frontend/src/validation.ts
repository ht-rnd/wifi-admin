import type { EncryptionType, WifiConfiguration } from './types';

export const SSID_MAX_LENGTH = 32;
export const PASSPHRASE_MIN_LENGTH = 8;
export const PASSPHRASE_MAX_LENGTH = 63;

const PASSPHRASE_TYPES: readonly EncryptionType[] = ['WPA_PSK', 'WPA2_PSK', 'WPA3_SAE'];
const PRINTABLE_ASCII = /^[\x20-\x7E]*$/;

export type ValidationErrors = Partial<Record<'ssid' | 'password', string>>;

export function requiresPassword(type: EncryptionType): boolean {
  return type !== 'OPEN';
}

export function isPassphraseType(type: EncryptionType): boolean {
  return PASSPHRASE_TYPES.includes(type);
}

export function validate(config: WifiConfiguration): ValidationErrors {
  const errors: ValidationErrors = {};
  const ssidError = validateSsid(config.ssid);
  const passwordError = validatePassword(config.encryptionType ?? 'OPEN', config.password ?? '');
  if (ssidError) errors.ssid = ssidError;
  if (passwordError) errors.password = passwordError;
  return errors;
}

export function toRequest(config: WifiConfiguration): WifiConfiguration {
  const encryptionType = config.encryptionType ?? 'OPEN';
  return requiresPassword(encryptionType)
    ? { ...config, encryptionType }
    : { cpeId: config.cpeId, wifiBand: config.wifiBand, ssid: config.ssid, encryptionType };
}

function validateSsid(ssid: string): string | undefined {
  if (!ssid.trim()) return 'SSID je obavezan';
  if (ssid.length > SSID_MAX_LENGTH) return `SSID može imati najviše ${SSID_MAX_LENGTH} znaka`;
  return undefined;
}

function validatePassword(type: EncryptionType, password: string): string | undefined {
  if (!requiresPassword(type)) return undefined;
  if (!password) return 'Lozinka je obavezna za odabrani tip šifriranja';
  if (!isPassphraseType(type)) return undefined;
  if (password.length < PASSPHRASE_MIN_LENGTH || password.length > PASSPHRASE_MAX_LENGTH) {
    return `Lozinka mora imati ${PASSPHRASE_MIN_LENGTH}–${PASSPHRASE_MAX_LENGTH} znakova`;
  }
  if (!PRINTABLE_ASCII.test(password)) return 'Lozinka smije sadržavati samo ispisive ASCII znakove (bez č, ć, ž...)';
  return undefined;
}
