import { useMemo, useState } from 'react'

const bands = ['BAND_2_4_GHZ', 'BAND_5_GHZ']
const encryptionTypes = ['OPEN', 'WEP', 'WPA_PSK', 'WPA2_PSK', 'WPA3_SAE', 'WPA2_ENTERPRISE']
const emptyConfiguration = {
  cpeId: '',
  wifiBand: 'BAND_2_4_GHZ',
  ssid: '',
  encryptionType: 'OPEN',
  password: '',
}

function App() {
  const [lookupId, setLookupId] = useState('CPE_001')
  const [configuration, setConfiguration] = useState(emptyConfiguration)
  const [credentials, setCredentials] = useState({ username: '', password: '' })
  const [status, setStatus] = useState({ type: 'idle', message: 'Load a CPE to begin.' })
  const [busy, setBusy] = useState(false)

  const authHeader = useMemo(() => {
    if (!credentials.username) return {}
    return { Authorization: `Basic ${btoa(`${credentials.username}:${credentials.password}`)}` }
  }, [credentials])

  async function request(path, options = {}) {
    const response = await fetch(path, {
      ...options,
      headers: { 'Content-Type': 'application/json', ...authHeader, ...options.headers },
    })
    const body = await response.json().catch(() => ({}))
    if (!response.ok) throw new Error(body.message || `Request failed with HTTP ${response.status}`)
    return body
  }

  async function loadConfiguration(event) {
    event.preventDefault()
    setBusy(true)
    try {
      const result = await request(`/wifi-parameter/${encodeURIComponent(lookupId.trim())}`)
      setConfiguration({ ...emptyConfiguration, ...result, password: result.password || '' })
      setStatus({ type: 'success', message: `${result.cpeId} loaded from the local database.` })
    } catch (error) {
      setStatus({ type: 'error', message: error.message })
    } finally {
      setBusy(false)
    }
  }

  async function saveConfiguration(event) {
    event.preventDefault()
    setBusy(true)
    try {
      const payload = {
        ...configuration,
        password: configuration.encryptionType === 'OPEN' ? null : configuration.password,
      }
      const result = await request('/wifi-parameter', { method: 'PUT', body: JSON.stringify(payload) })
      setConfiguration({ ...emptyConfiguration, ...result, password: result.password || '' })
      setStatus({ type: 'success', message: `${result.cpeId} updated on the platform and in the database.` })
    } catch (error) {
      setStatus({ type: 'error', message: error.message })
    } finally {
      setBusy(false)
    }
  }

  function updateField(event) {
    const { name, value } = event.target
    setConfiguration((current) => ({
      ...current,
      [name]: value,
      ...(name === 'encryptionType' && value === 'OPEN' ? { password: '' } : {}),
    }))
  }

  return (
    <main className="shell">
      <header className="hero">
        <div>
          <p className="eyebrow">Network operations</p>
          <h1>WiFi Admin</h1>
          <p className="subtitle">Inspect and update router WiFi settings through the REST-to-SOAP gateway.</p>
        </div>
        <div className="signal" aria-hidden="true"><i /><i /><i /></div>
      </header>

      <section className="grid">
        <aside className="panel sidebar">
          <h2>Find a router</h2>
          <form onSubmit={loadConfiguration}>
            <label htmlFor="lookupId">CPE identifier</label>
            <div className="lookup">
              <input id="lookupId" value={lookupId} onChange={(event) => setLookupId(event.target.value)} required />
              <button disabled={busy} type="submit">Load</button>
            </div>
          </form>

          <details>
            <summary>Production credentials</summary>
            <label htmlFor="username">Username</label>
            <input id="username" value={credentials.username}
                   onChange={(event) => setCredentials({ ...credentials, username: event.target.value })} />
            <label htmlFor="authPassword">Password</label>
            <input id="authPassword" type="password" value={credentials.password}
                   onChange={(event) => setCredentials({ ...credentials, password: event.target.value })} />
          </details>

          <div className={`status ${status.type}`} role="status">{status.message}</div>
        </aside>

        <section className="panel editor">
          <div className="section-heading">
            <div><p className="eyebrow">Configuration</p><h2>{configuration.cpeId || 'No CPE loaded'}</h2></div>
            <span className="badge">Database backed</span>
          </div>

          <form onSubmit={saveConfiguration}>
            <div className="form-grid">
              <label>CPE ID<input name="cpeId" value={configuration.cpeId} readOnly /></label>
              <label>WiFi band<select name="wifiBand" value={configuration.wifiBand} onChange={updateField}>
                {bands.map((band) => <option key={band}>{band}</option>)}
              </select></label>
              <label className="wide">Network name (SSID)<input name="ssid" value={configuration.ssid} onChange={updateField} required /></label>
              <label>Encryption<select name="encryptionType" value={configuration.encryptionType} onChange={updateField}>
                {encryptionTypes.map((type) => <option key={type}>{type}</option>)}
              </select></label>
              <label>Password<input name="password" type="password" value={configuration.password} onChange={updateField}
                                    disabled={configuration.encryptionType === 'OPEN'}
                                    required={configuration.encryptionType !== 'OPEN'} /></label>
            </div>
            <button className="primary" type="submit" disabled={busy || !configuration.cpeId}>
              {busy ? 'Working…' : 'Save configuration'}
            </button>
          </form>
        </section>
      </section>
    </main>
  )
}

export default App
