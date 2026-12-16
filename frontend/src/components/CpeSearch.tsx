import { useState, type FormEvent } from 'react';

interface Props {
  onSearch: (cpeId: string) => void;
  busy: boolean;
}

export default function CpeSearch({ onSearch, busy }: Props) {
  const [cpeId, setCpeId] = useState('');

  function submit(event: FormEvent) {
    event.preventDefault();
    onSearch(cpeId.trim());
  }

  return (
    <form className="card search" onSubmit={submit}>
      <label htmlFor="cpe-id">CPE ID</label>
      <div className="row">
        <input id="cpe-id" placeholder="npr. CPE_001" value={cpeId} onChange={(e) => setCpeId(e.target.value)} />
        <button type="submit" disabled={busy || !cpeId.trim()}>
          Dohvati
        </button>
      </div>
    </form>
  );
}
