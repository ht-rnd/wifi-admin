import { useState, type FormEvent } from 'react';
import {
  ENCRYPTION_TYPES,
  ENCRYPTION_TYPE_LABELS,
  WIFI_BANDS,
  WIFI_BAND_LABELS,
  type EncryptionType,
  type WifiBand,
  type WifiConfiguration,
} from '../types';
import {
  PASSPHRASE_MAX_LENGTH,
  PASSPHRASE_MIN_LENGTH,
  SSID_MAX_LENGTH,
  isPassphraseType,
  requiresPassword,
  toRequest,
  validate,
  type ValidationErrors,
} from '../validation';

interface Props {
  initial: WifiConfiguration;
  onSave: (config: WifiConfiguration) => void;
  busy: boolean;
}

export default function WifiConfigForm({ initial, onSave, busy }: Props) {
  const [config, setConfig] = useState<WifiConfiguration>({ ...initial, encryptionType: initial.encryptionType ?? 'OPEN' });
  const [errors, setErrors] = useState<ValidationErrors>({});
  const [showPassword, setShowPassword] = useState(false);

  const encryptionType = config.encryptionType ?? 'OPEN';

  function update(changes: Partial<WifiConfiguration>) {
    setConfig((current) => ({ ...current, ...changes }));
  }

  function submit(event: FormEvent) {
    event.preventDefault();
    const validationErrors = validate(config);
    setErrors(validationErrors);
    if (Object.keys(validationErrors).length === 0) {
      onSave(toRequest(config));
    }
  }

  return (
    <form className="card" onSubmit={submit} noValidate>
      <h2>{config.cpeId}</h2>

      <label htmlFor="wifi-band">Frekvencijski pojas</label>
      <select id="wifi-band" value={config.wifiBand} onChange={(e) => update({ wifiBand: e.target.value as WifiBand })}>
        {WIFI_BANDS.map((band) => (
          <option key={band} value={band}>
            {WIFI_BAND_LABELS[band]}
          </option>
        ))}
      </select>

      <label htmlFor="ssid">Naziv mreže (SSID)</label>
      <input
        id="ssid"
        value={config.ssid}
        maxLength={SSID_MAX_LENGTH}
        onChange={(e) => update({ ssid: e.target.value })}
        aria-invalid={Boolean(errors.ssid)}
      />
      {errors.ssid && <p className="error">{errors.ssid}</p>}

      <label htmlFor="encryption-type">Šifriranje</label>
      <select
        id="encryption-type"
        value={encryptionType}
        onChange={(e) => update({ encryptionType: e.target.value as EncryptionType })}
      >
        {ENCRYPTION_TYPES.map((type) => (
          <option key={type} value={type}>
            {ENCRYPTION_TYPE_LABELS[type]}
          </option>
        ))}
      </select>

      {requiresPassword(encryptionType) && (
        <>
          <label htmlFor="wifi-password">Lozinka mreže</label>
          <input
            id="wifi-password"
            type={showPassword ? 'text' : 'password'}
            autoComplete="new-password"
            value={config.password ?? ''}
            onChange={(e) => update({ password: e.target.value })}
            aria-invalid={Boolean(errors.password)}
          />
          {isPassphraseType(encryptionType) && (
            <p className="hint">
              {PASSPHRASE_MIN_LENGTH}–{PASSPHRASE_MAX_LENGTH} znakova, samo ASCII
            </p>
          )}
          {errors.password && <p className="error">{errors.password}</p>}
          <label className="checkbox">
            <input type="checkbox" checked={showPassword} onChange={(e) => setShowPassword(e.target.checked)} />
            Prikaži lozinku
          </label>
        </>
      )}

      <button type="submit" disabled={busy}>
        {busy ? 'Spremam…' : 'Spremi'}
      </button>
    </form>
  );
}
