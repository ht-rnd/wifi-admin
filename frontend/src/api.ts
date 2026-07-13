import type { ErrorBody, WifiConfiguration } from "./types";

/**
 * Thrown for any non-2xx API response, carrying the backend's ErrorBody and
 * HTTP status so the UI can present a meaningful message.
 */
export class ApiError extends Error {
  status: number;
  code?: string;

  constructor(status: number, body: ErrorBody | null) {
    super(body?.message ?? `Request failed (${status})`);
    this.status = status;
    this.code = body?.code;
  }
}

async function parseError(response: Response): Promise<ApiError> {
  let body: ErrorBody | null = null;
  try {
    body = (await response.json()) as ErrorBody;
  } catch {
    // non-JSON error body — fall back to status only
  }
  return new ApiError(response.status, body);
}

export async function getWifiParameter(cpeId: string): Promise<WifiConfiguration> {
  const response = await fetch(`/wifi-parameter/${encodeURIComponent(cpeId)}`);
  if (!response.ok) {
    throw await parseError(response);
  }
  return (await response.json()) as WifiConfiguration;
}

export async function updateWifiParameter(
  config: WifiConfiguration,
): Promise<WifiConfiguration> {
  const response = await fetch("/wifi-parameter", {
    method: "PUT",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(config),
  });
  if (!response.ok) {
    throw await parseError(response);
  }
  return (await response.json()) as WifiConfiguration;
}
