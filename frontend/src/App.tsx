import { useState } from 'react';
import LoginForm from './components/LoginForm';
import WifiAdminPage from './components/WifiAdminPage';
import type { Credentials } from './types';

export default function App() {
  const [credentials, setCredentials] = useState<Credentials | null>(null);
  const [loginError, setLoginError] = useState<string | null>(null);

  function login(newCredentials: Credentials) {
    setLoginError(null);
    setCredentials(newCredentials);
  }

  function logout(reason: string | null = null) {
    setCredentials(null);
    setLoginError(reason);
  }

  if (!credentials) {
    return <LoginForm onLogin={login} error={loginError} />;
  }

  return (
    <div className="page">
      <header className="topbar">
        <h1>WiFi Admin</h1>
        <div className="topbar-user">
          <span>{credentials.username}</span>
          <button type="button" className="secondary" onClick={() => logout()}>
            Odjava
          </button>
        </div>
      </header>
      <main>
        <WifiAdminPage
          credentials={credentials}
          onUnauthorized={() => logout('Pogrešno korisničko ime ili lozinka.')}
        />
      </main>
    </div>
  );
}
