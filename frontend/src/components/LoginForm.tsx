import { useState, type FormEvent } from 'react';
import type { Credentials } from '../types';

interface Props {
  onLogin: (credentials: Credentials) => void;
  error: string | null;
}

export default function LoginForm({ onLogin, error }: Props) {
  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');

  function submit(event: FormEvent) {
    event.preventDefault();
    onLogin({ username: username.trim(), password });
  }

  return (
    <div className="login">
      <form className="card" onSubmit={submit}>
        <h1>WiFi Admin</h1>
        <p className="muted">Prijava za upravljanje WiFi postavkama CPE uređaja</p>

        <label htmlFor="username">Korisničko ime</label>
        <input id="username" autoComplete="username" value={username} onChange={(e) => setUsername(e.target.value)} />

        <label htmlFor="login-password">Lozinka</label>
        <input
          id="login-password"
          type="password"
          autoComplete="current-password"
          value={password}
          onChange={(e) => setPassword(e.target.value)}
        />

        {error && <p className="error" role="alert">{error}</p>}

        <button type="submit" disabled={!username.trim() || !password}>
          Prijava
        </button>
      </form>
    </div>
  );
}
