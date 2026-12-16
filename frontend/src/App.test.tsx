import { render, screen } from '@testing-library/react';
import userEvent, { type UserEvent } from '@testing-library/user-event';
import { afterEach, describe, expect, it, vi } from 'vitest';
import App from './App';
import type { WifiConfiguration } from './types';

const CPE_001: WifiConfiguration = {
  cpeId: 'CPE_001',
  wifiBand: 'BAND_2_4_GHZ',
  ssid: 'Office-2G',
  encryptionType: 'WPA2_PSK',
  password: 'seed-wifi-01',
};

function jsonResponse(status: number, body: unknown): Response {
  return new Response(JSON.stringify(body), { status, headers: { 'Content-Type': 'application/json' } });
}

function mockFetch(...responses: Response[]) {
  const fetchMock = vi.fn();
  responses.forEach((response) => fetchMock.mockResolvedValueOnce(response));
  vi.stubGlobal('fetch', fetchMock);
  return fetchMock;
}

async function loginAndSearch(user: UserEvent, cpeId: string) {
  await user.type(screen.getByLabelText('Korisničko ime'), 'mojtelekom');
  await user.type(screen.getByLabelText('Lozinka'), 'dev-lozinka');
  await user.click(screen.getByRole('button', { name: 'Prijava' }));
  await user.type(screen.getByLabelText('CPE ID'), cpeId);
  await user.click(screen.getByRole('button', { name: 'Dohvati' }));
}

describe('App', () => {
  afterEach(() => {
    vi.unstubAllGlobals();
  });

  it('loads configuration using HTTP Basic credentials', async () => {
    const fetchMock = mockFetch(jsonResponse(200, CPE_001));
    render(<App />);

    await loginAndSearch(userEvent.setup(), 'CPE_001');

    expect(await screen.findByDisplayValue('Office-2G')).toBeInTheDocument();
    const [url, init] = fetchMock.mock.calls[0];
    expect(url).toBe('/wifi-parameter/CPE_001');
    expect(init.headers.Authorization).toBe(`Basic ${btoa('mojtelekom:dev-lozinka')}`);
  });

  it('sends changes with PUT and confirms success', async () => {
    const changed = { ...CPE_001, ssid: 'Novo-ime' };
    const fetchMock = mockFetch(jsonResponse(200, CPE_001), jsonResponse(200, changed));
    render(<App />);
    const user = userEvent.setup();
    await loginAndSearch(user, 'CPE_001');

    const ssid = await screen.findByLabelText('Naziv mreže (SSID)');
    await user.clear(ssid);
    await user.type(ssid, 'Novo-ime');
    await user.click(screen.getByRole('button', { name: 'Spremi' }));

    expect(await screen.findByText('Promjene su spremljene.')).toBeInTheDocument();
    const [url, init] = fetchMock.mock.calls[1];
    expect(url).toBe('/wifi-parameter');
    expect(init.method).toBe('PUT');
    expect(JSON.parse(init.body)).toEqual(changed);
  });

  it('shows backend message for unknown CPE', async () => {
    mockFetch(jsonResponse(404, { message: "CPE 'CPE_999' ne postoji na platformi", code: 'CPE_NOT_FOUND' }));
    render(<App />);

    await loginAndSearch(userEvent.setup(), 'CPE_999');

    expect(await screen.findByRole('alert')).toHaveTextContent("CPE 'CPE_999' ne postoji na platformi");
  });

  it('returns to login when credentials are rejected', async () => {
    mockFetch(jsonResponse(401, { message: 'Potrebna je autentikacija (HTTP Basic)', code: 'UNAUTHORIZED' }));
    render(<App />);

    await loginAndSearch(userEvent.setup(), 'CPE_001');

    expect(await screen.findByText('Pogrešno korisničko ime ili lozinka.')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Prijava' })).toBeInTheDocument();
  });
});
