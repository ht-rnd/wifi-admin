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

  function handleReset() {
    setForm(null)
    setError(null)
    setSuccessMsg(null)
    setCpeIdInput('')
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
  const [showPassword, setShowPassword] = useState(false)

  return (
    <div className="page">
      <header className="topbar">
        <div className="topbar-logo">
          <img src="/ht-logo-magenta.svg" alt="T" className="logo-img" />
        </div>
        <nav className="topbar-nav">
          <span className="nav-tab active">WI-FI ADMIN</span>
        </nav>
      </header>

      <main className="content">
        <div className="card">
          <div className="card-desc">
            Dohvaćanje i postavljanje parametara WiFi mreže na HT routeru.
          </div>

          <div className="field-row">
            <label>CPE identifikator</label>
            <div className="input-with-btn">
              <input
                type="text"
                placeholder="npr. CPE_001"
                value={cpeIdInput}
                onChange={e => setCpeIdInput(e.target.value.toUpperCase())}
                onKeyDown={e => e.key === 'Enter' && handleFetch()}
                disabled={!!form}
              />
              {!form && (
                <button className="btn-primary" onClick={handleFetch} disabled={loading}>
                  {loading ? 'Učitavanje…' : 'Dohvati'}
                </button>
              )}
            </div>
          </div>
        </div>

        {error && <div className="msg error">{error}</div>}
        {successMsg && <div className="msg success">{successMsg}</div>}

        {form && (
          <div className="card">
            <form onSubmit={handleSubmit}>
              <div className="field-row">
                <label>WiFi pojas</label>
                <select value={form.wifiBand} onChange={e => handleChange('wifiBand', e.target.value)}>
                  {WIFI_BANDS.map(b => <option key={b} value={b}>{b}</option>)}
                </select>
              </div>

              <div className="field-row">
                <label>SSID</label>
                <input
                  type="text"
                  value={form.ssid}
                  onChange={e => handleChange('ssid', e.target.value)}
                  required
                />
              </div>

              <div className="field-row">
                <label>Tip enkripcije</label>
                <select
                  value={form.encryptionType || 'OPEN'}
                  onChange={e => handleChange('encryptionType', e.target.value)}
                >
                  {ENCRYPTION_TYPES.map(t => <option key={t} value={t}>{t}</option>)}
                </select>
              </div>

              {needsPassword && (
                <div className="field-row">
                  <label>Lozinka</label>
                  <div className="input-eye-wrap">
                    <input
                      type={showPassword ? 'text' : 'password'}
                      value={form.password || ''}
                      onChange={e => handleChange('password', e.target.value)}
                      required
                    />
                    <button type="button" className="btn-eye" onClick={() => setShowPassword(v => !v)} tabIndex={-1}>
                      {showPassword ? (
                        <svg xmlns="http://www.w3.org/2000/svg" width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
                          <path d="M1 12s4-8 11-8 11 8 11 8-4 8-11 8-11-8-11-8z"/>
                          <circle cx="12" cy="12" r="3"/>
                        </svg>
                      ) : (
                        <svg xmlns="http://www.w3.org/2000/svg" width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
                          <path d="M17.94 17.94A10.07 10.07 0 0 1 12 20c-7 0-11-8-11-8a18.45 18.45 0 0 1 5.06-5.94"/>
                          <path d="M9.9 4.24A9.12 9.12 0 0 1 12 4c7 0 11 8 11 8a18.5 18.5 0 0 1-2.16 3.19"/>
                          <line x1="1" y1="1" x2="23" y2="23"/>
                        </svg>
                      )}
                    </button>
                  </div>
                </div>
              )}

              <div className="btn-row">
                <button type="submit" className="btn-primary" disabled={loading}>
                  {loading ? 'Spremanje…' : 'Spremi'}
                </button>
                <button type="button" className="btn-secondary" onClick={handleReset}>
                  Odustani
                </button>
              </div>
            </form>
          </div>
        )}
      </main>
    </div>
  )
}

export default App
