import type { Credentials, ErrorBody, WifiConfiguration } from '../types';

const BASE_PATH = '/wifi-parameter';

export class ApiError extends Error {
  constructor(
    readonly status: number,
    readonly code: string,
    message: string,
  ) {
    super(message);
  }

  get isUnauthorized(): boolean {
    return this.status === 401;
  }
}

export function getWifiParameter(credentials: Credentials, cpeId: string): Promise<WifiConfiguration> {
  return request(credentials, `${BASE_PATH}/${encodeURIComponent(cpeId)}`, { method: 'GET' });
}

export function updateWifiParameter(credentials: Credentials, config: WifiConfiguration): Promise<WifiConfiguration> {
  return request(credentials, BASE_PATH, {
    method: 'PUT',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(config),
  });
}

async function request<T>(credentials: Credentials, path: string, init: RequestInit): Promise<T> {
  const response = await fetch(path, {
    ...init,
    headers: {
      ...init.headers,
      Accept: 'application/json',
      Authorization: basicAuth(credentials),
      // bez ovoga bi preglednik na 401 otvorio svoj prozor za prijavu (vidi SecurityConfig na backendu)
      'X-Requested-With': 'XMLHttpRequest',
    },
  });
  if (!response.ok) {
    throw await toApiError(response);
  }
  return response.json() as Promise<T>;
}

async function toApiError(response: Response): Promise<ApiError> {
  try {
    const body = (await response.json()) as ErrorBody;
    return new ApiError(response.status, body.code, body.message);
  } catch {
    return new ApiError(
      response.status,
      `HTTP_${response.status}`,
      `Server nije vratio ispravan odgovor (HTTP ${response.status}). Radi li backend na portu 8081?`,
    );
  }
}

function basicAuth({ username, password }: Credentials): string {
  const utf8Bytes = new TextEncoder().encode(`${username}:${password}`);
  return `Basic ${btoa(String.fromCharCode(...utf8Bytes))}`;
}
