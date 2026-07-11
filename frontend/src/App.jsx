import { useState } from 'react'
import './App.css'

const API_BASE = 'http://localhost:8081'
const AUTH_HEADER = 'Basic ' + btoa('admin:admin')

const WIFI_BANDS = ['BAND_2_4_GHZ', 'BAND_5_GHZ']
const ENCRYPTION_TYPES = ['OPEN', 'WEP', 'WPA_PSK', 'WPA2_PSK', 'WPA3_SAE', 'WPA2_ENTERPRISE']
const PASSWORD_REQUIRED = ['WEP', 'WPA_PSK', 'WPA2_PSK', 'WPA3_SAE', 'WPA2_ENTERPRISE']

function App() {
  const [cpeIdInput, setCpeIdInput] = useState('')
  const [form, setForm] = useState(null)
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState(null)
  const [successMsg, setSuccessMsg] = useState(null)

  async function handleFetch() {
    if (!cpeIdInput.trim()) return
    setLoading(true)
    setError(null)
    setSuccessMsg(null)
    setForm(null)
    try {
      const res = await fetch(`${API_BASE}/wifi-parameter/${encodeURIComponent(cpeIdInput.trim())}`, {
        headers: { 'Authorization': AUTH_HEADER },
      })
      const data = await res.json()
      if (!res.ok) throw new Error(data.message || `HTTP ${res.status}`)
      setForm(data)
    } catch (e) {
      setError(e.message)
    } finally {
      setLoading(false)
    }
  }

  async function handleSubmit(e) {
    e.preventDefault()
    setLoading(true)
    setError(null)
    setSuccessMsg(null)
    try {
      const body = { ...form }
      if (!PASSWORD_REQUIRED.includes(body.encryptionType)) delete body.password
      const res = await fetch(`${API_BASE}/wifi-parameter`, {
        method: 'PUT',
        headers: { 'Authorization': AUTH_HEADER, 'Content-Type': 'application/json' },
        body: JSON.stringify(body),
      })
      const data = await res.json()
      if (!res.ok) throw new Error(data.message || `HTTP ${res.status}`)
      setForm(data)
      setSuccessMsg('Konfiguracija uspješno ažurirana.')
    } catch (e) {
      setError(e.message)
    } finally {
      setLoading(false)
    }
  }

  function handleChange(field, value) {
    setForm(prev => {
      const next = { ...prev, [field]: value }
      if (field === 'encryptionType' && !PASSWORD_REQUIRED.includes(value)) {
        next.password = ''
      }
      return next
    })
  }

  const needsPassword = form && PASSWORD_REQUIRED.includes(form.encryptionType)

  return (
    <div className="container">
      <h1>WiFi Admin</h1>

      <div className="search-row">
        <input
          type="text"
          placeholder="CPE ID (npr. CPE_001)"
          value={cpeIdInput}
          onChange={e => setCpeIdInput(e.target.value)}
          onKeyDown={e => e.key === 'Enter' && handleFetch()}
        />
        <button onClick={handleFetch} disabled={loading}>
          {loading && !form ? 'Učitavanje…' : 'Dohvati'}
        </button>
      </div>

      {error && <div className="msg error">{error}</div>}
      {successMsg && <div className="msg success">{successMsg}</div>}

      {form && (
        <form onSubmit={handleSubmit} className="config-form">
          <div className="field">
            <label>CPE ID</label>
            <input type="text" value={form.cpeId} disabled />
          </div>

          <div className="field">
            <label>WiFi pojas</label>
            <select value={form.wifiBand} onChange={e => handleChange('wifiBand', e.target.value)}>
              {WIFI_BANDS.map(b => <option key={b} value={b}>{b}</option>)}
            </select>
          </div>

          <div className="field">
            <label>SSID</label>
            <input
              type="text"
              value={form.ssid}
              onChange={e => handleChange('ssid', e.target.value)}
              required
            />
          </div>

          <div className="field">
            <label>Tip enkripcije</label>
            <select
              value={form.encryptionType || 'OPEN'}
              onChange={e => handleChange('encryptionType', e.target.value)}
            >
              {ENCRYPTION_TYPES.map(t => <option key={t} value={t}>{t}</option>)}
            </select>
          </div>

          {needsPassword && (
            <div className="field">
              <label>Lozinka</label>
              <input
                type="password"
                value={form.password || ''}
                onChange={e => handleChange('password', e.target.value)}
                required
              />
            </div>
          )}

          <button type="submit" disabled={loading}>
            {loading && form ? 'Spremanje…' : 'Spremi'}
          </button>
        </form>
      )}
    </div>
  )
}

export default App
