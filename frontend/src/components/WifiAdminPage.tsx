import { useState } from 'react';
import { ApiError, getWifiParameter, updateWifiParameter } from '../api/wifiApi';
import type { Credentials, WifiConfiguration } from '../types';
import CpeSearch from './CpeSearch';
import WifiConfigForm from './WifiConfigForm';

interface Props {
  credentials: Credentials;
  onUnauthorized: () => void;
}

export default function WifiAdminPage({ credentials, onUnauthorized }: Props) {
  const [configuration, setConfiguration] = useState<WifiConfiguration | null>(null);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [success, setSuccess] = useState<string | null>(null);

  async function run(action: () => Promise<void>) {
    setBusy(true);
    setError(null);
    setSuccess(null);
    try {
      await action();
    } catch (e) {
      handleError(e);
    } finally {
      setBusy(false);
    }
  }

  function handleError(e: unknown) {
    if (e instanceof ApiError && e.isUnauthorized) {
      onUnauthorized();
    } else if (e instanceof ApiError) {
      setError(e.message);
    } else {
      setError('Server nije dostupan. Provjeri radi li backend.');
    }
  }

  const search = (cpeId: string) =>
    run(async () => {
      setConfiguration(null);
      setConfiguration(await getWifiParameter(credentials, cpeId));
    });

  const save = (changed: WifiConfiguration) =>
    run(async () => {
      setConfiguration(await updateWifiParameter(credentials, changed));
      setSuccess('Promjene su spremljene.');
    });

  return (
    <>
      <CpeSearch onSearch={search} busy={busy} />

      {error && <p className="error banner" role="alert">{error}</p>}
      {success && <p className="success banner" role="status">{success}</p>}

      {configuration && (
        <WifiConfigForm key={configuration.cpeId} initial={configuration} onSave={save} busy={busy} />
      )}
    </>
  );
}
