import { useState } from "react";
import { ApiError, getWifiParameter, updateWifiParameter } from "./api";
import {
  ENCRYPTION_TYPES,
  WIFI_BANDS,
  encryptionNeedsPassword,
  type EncryptionType,
  type WifiBand,
  type WifiConfiguration,
} from "./types";

type Status = { kind: "idle" | "loading" | "error" | "success"; message?: string };

export function App() {
  const [cpeId, setCpeId] = useState("CPE_001");
  const [config, setConfig] = useState<WifiConfiguration | null>(null);
  const [status, setStatus] = useState<Status>({ kind: "idle" });

  async function handleFetch() {
    setStatus({ kind: "loading" });
    setConfig(null);
    try {
      const result = await getWifiParameter(cpeId.trim());
      setConfig({ ...result, encryptionType: result.encryptionType ?? "OPEN" });
      setStatus({ kind: "idle" });
    } catch (e) {
      setStatus({ kind: "error", message: describe(e) });
    }
  }

  async function handleSave() {
    if (!config) return;
    const needsPassword = encryptionNeedsPassword(config.encryptionType);
    if (needsPassword && !config.password?.trim()) {
      setStatus({ kind: "error", message: `Lozinka je obavezna za ${config.encryptionType}.` });
      return;
    }
    setStatus({ kind: "loading" });
    try {
      const payload: WifiConfiguration = {
        ...config,
        password: needsPassword ? config.password : undefined,
      };
      const result = await updateWifiParameter(payload);
      setConfig({ ...result, encryptionType: result.encryptionType ?? "OPEN" });
      setStatus({ kind: "success", message: "Konfiguracija je spremljena." });
    } catch (e) {
      setStatus({ kind: "error", message: describe(e) });
    }
  }

  function update<K extends keyof WifiConfiguration>(key: K, value: WifiConfiguration[K]) {
    setConfig((prev) => (prev ? { ...prev, [key]: value } : prev));
    setStatus({ kind: "idle" });
  }

  const passwordRequired = config ? encryptionNeedsPassword(config.encryptionType) : false;

  return (
    <main className="container">
      <h1>WiFi Admin</h1>
      <p className="subtitle">Dohvat i izmjena WiFi parametara CPE uređaja</p>

      <section className="card">
        <label htmlFor="cpeId">CPE ID</label>
        <div className="row">
          <input
            id="cpeId"
            value={cpeId}
            onChange={(e) => setCpeId(e.target.value)}
            placeholder="npr. CPE_001"
            onKeyDown={(e) => e.key === "Enter" && handleFetch()}
          />
          <button onClick={handleFetch} disabled={status.kind === "loading" || !cpeId.trim()}>
            Dohvati
          </button>
        </div>
      </section>

      {config && (
        <section className="card">
          <h2>Konfiguracija: {config.cpeId}</h2>

          <label htmlFor="ssid">SSID</label>
          <input id="ssid" value={config.ssid} onChange={(e) => update("ssid", e.target.value)} />

          <label htmlFor="band">Frekvencijski pojas</label>
          <select
            id="band"
            value={config.wifiBand}
            onChange={(e) => update("wifiBand", e.target.value as WifiBand)}
          >
            {WIFI_BANDS.map((b) => (
              <option key={b} value={b}>
                {b}
              </option>
            ))}
          </select>

          <label htmlFor="encryption">Šifriranje</label>
          <select
            id="encryption"
            value={config.encryptionType}
            onChange={(e) => update("encryptionType", e.target.value as EncryptionType)}
          >
            {ENCRYPTION_TYPES.map((t) => (
              <option key={t} value={t}>
                {t}
              </option>
            ))}
          </select>

          {passwordRequired && (
            <>
              <label htmlFor="password">Lozinka</label>
              <input
                id="password"
                type="text"
                value={config.password ?? ""}
                onChange={(e) => update("password", e.target.value)}
                placeholder="Lozinka mreže"
              />
            </>
          )}

          <button className="primary" onClick={handleSave} disabled={status.kind === "loading"}>
            Spremi
          </button>
        </section>
      )}

      {status.message && (
        <p className={`banner ${status.kind}`}>{status.message}</p>
      )}
    </main>
  );
}

function describe(e: unknown): string {
  if (e instanceof ApiError) {
    if (e.status === 404) return `CPE nije pronađen (${e.code ?? "404"}).`;
    if (e.status === 502) return "Greška u komunikaciji s platformom.";
    return e.message;
  }
  return "Neočekivana greška.";
}
