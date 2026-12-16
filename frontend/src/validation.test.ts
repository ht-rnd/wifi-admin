import { describe, expect, it } from 'vitest';
import type { WifiConfiguration } from './types';
import { toRequest, validate } from './validation';

const base: WifiConfiguration = { cpeId: 'CPE_001', wifiBand: 'BAND_5_GHZ', ssid: 'Office-5G' };

describe('validate', () => {
  it('accepts open network without password', () => {
    expect(validate({ ...base, encryptionType: 'OPEN' })).toEqual({});
  });

  it('treats missing encryption type as open network', () => {
    expect(validate(base)).toEqual({});
  });

  it('requires ssid', () => {
    expect(validate({ ...base, ssid: '  ' }).ssid).toBeDefined();
  });

  it('rejects ssid longer than 32 characters', () => {
    expect(validate({ ...base, ssid: 'x'.repeat(33) }).ssid).toBeDefined();
  });

  it('requires password for WPA2', () => {
    expect(validate({ ...base, encryptionType: 'WPA2_PSK' }).password).toBeDefined();
  });

  it.each(['kratka', 'x'.repeat(64)])('rejects WPA2 password of wrong length: %s', (password) => {
    expect(validate({ ...base, encryptionType: 'WPA2_PSK', password }).password).toBeDefined();
  });

  it('rejects non-ASCII WPA2 password', () => {
    expect(validate({ ...base, encryptionType: 'WPA2_PSK', password: 'lozinka-čćž' }).password).toBeDefined();
  });

  it('accepts short WEP password because length rule applies only to WPA', () => {
    expect(validate({ ...base, encryptionType: 'WEP', password: 'abc' })).toEqual({});
  });
});

describe('toRequest', () => {
  it('drops password for open network', () => {
    expect(toRequest({ ...base, encryptionType: 'OPEN', password: 'stara' })).toEqual({ ...base, encryptionType: 'OPEN' });
  });

  it('fills in OPEN when encryption type is missing', () => {
    expect(toRequest(base).encryptionType).toBe('OPEN');
  });
});
