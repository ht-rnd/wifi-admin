import { getApiBaseUrl } from "@/lib/runtimeEnv";
import type { Role } from "@/context/AuthContext";
import type { WifiConfiguration, WifiConfigSummary } from "@/types/wifi";

/** Error thrown for any non-2xx response, carrying the HTTP status. */
export class ApiError extends Error {
  readonly status: number;
  readonly body: unknown;
  constructor(status: number, message: string, body?: unknown) {
    super(message);
    this.name = "ApiError";
    this.status = status;
    this.body = body;
  }
}

export interface LoginResult {
  token: string;
  role: Role;
}

export interface ApiClientOptions {
  /** Current bearer token, or null when unauthenticated. Read fresh per request. */
  getToken: () => string | null;
  /** Called on a 401 from a protected endpoint (session expired / invalid token). */
  onUnauthorized: () => void;
  /** Called on a 403 (authenticated but role lacks permission). */
  onForbidden: () => void;
  /** Override the base URL (tests). Defaults to the runtime-configured value. */
  baseUrl?: string;
}

interface RequestOptions {
  method?: string;
  body?: unknown;
  /**
   * Skip the global 401 handler. Used by `login`, where a 401 means "wrong
   * credentials" (handled inline on the login page) — not "session expired".
   */
  skipAuthInterceptor?: boolean;
}

export interface ApiClient {
  login: (username: string, password: string) => Promise<LoginResult>;
  listWifiConfigs: () => Promise<WifiConfigSummary[]>;
  getWifiConfig: (cpeId: string) => Promise<WifiConfiguration>;
  updateWifiConfig: (config: WifiConfiguration) => Promise<WifiConfiguration>;
}

/** Page size used when aggregating the paginated list into a full dataset. */
const PAGE_FETCH_SIZE = 100;

/** Subset of a Spring Data `Page` (or `PagedModel`) response we rely on. */
export interface SpringPage<T> {
  content: T[];
  totalPages: number;
  totalElements: number;
  number: number;
  size: number;
}

/**
 * Normalizes a Spring paging response into {@link SpringPage}. Tolerates all three
 * shapes we might see: the classic `Page` serialization (`totalPages` at the root),
 * the newer `PagedModel` (`page: { totalPages, ... }`), and a bare array (fallback).
 */
function normalizePage<T>(raw: unknown): SpringPage<T> {
  if (Array.isArray(raw)) {
    return {
      content: raw as T[],
      totalPages: 1,
      totalElements: raw.length,
      number: 0,
      size: raw.length,
    };
  }
  const b = (raw ?? {}) as Record<string, unknown>;
  const page = (b.page ?? {}) as Record<string, unknown>;
  const content = Array.isArray(b.content) ? (b.content as T[]) : [];
  const num = (v: unknown, fallback: number) =>
    typeof v === "number" ? v : fallback;
  return {
    content,
    totalPages: num(b.totalPages, num(page.totalPages, 1)),
    totalElements: num(b.totalElements, num(page.totalElements, content.length)),
    number: num(b.number, num(page.number, 0)),
    size: num(b.size, num(page.size, content.length)),
  };
}

/**
 * Builds the HTTP client. All data operations target the **versioned** API
 * (`/2.0/wifi-parameter…`); the legacy unversioned paths are never called from
 * here. A bearer token (when present) is attached to every request, and a global
 * response interceptor routes 401 → onUnauthorized and 403 → onForbidden.
 */
export function createApiClient(options: ApiClientOptions): ApiClient {
  const baseUrl = options.baseUrl ?? getApiBaseUrl();

  async function request<T>(path: string, opts: RequestOptions = {}): Promise<T> {
    const headers: Record<string, string> = { Accept: "application/json" };
    const token = options.getToken();
    if (token) headers.Authorization = `Bearer ${token}`;
    if (opts.body !== undefined) headers["Content-Type"] = "application/json";

    let response: Response;
    try {
      response = await fetch(`${baseUrl}${path}`, {
        method: opts.method ?? "GET",
        headers,
        body: opts.body !== undefined ? JSON.stringify(opts.body) : undefined,
      });
    } catch (networkError) {
      throw new ApiError(0, "Network error — the API is unreachable.", networkError);
    }

    if (!opts.skipAuthInterceptor) {
      if (response.status === 401) {
        options.onUnauthorized();
      } else if (response.status === 403) {
        options.onForbidden();
      }
    }

    if (!response.ok) {
      const body = await safeJson(response);
      throw new ApiError(response.status, errorMessage(response.status, body), body);
    }

    if (response.status === 204) return undefined as T;
    return (await safeJson(response)) as T;
  }

  async function fetchConfigPage(page: number): Promise<SpringPage<WifiConfigSummary>> {
    const raw = await request<unknown>(
      `/2.0/wifi-parameter?page=${page}&size=${PAGE_FETCH_SIZE}&sort=cpeId`,
    );
    return normalizePage<WifiConfigSummary>(raw);
  }

  // The list endpoint is paginated, but the table's client-side filtering and the
  // dashboard cards need the whole dataset to be correct — so aggregate every page.
  async function listAllWifiConfigs(): Promise<WifiConfigSummary[]> {
    const first = await fetchConfigPage(0);
    if (first.totalPages <= 1) return first.content;
    const rest = await Promise.all(
      Array.from({ length: first.totalPages - 1 }, (_, i) => fetchConfigPage(i + 1)),
    );
    return rest.reduce((acc, p) => acc.concat(p.content), first.content);
  }

  return {
    login: (username, password) =>
      request<LoginResult>("/auth/login", {
        method: "POST",
        body: { username, password },
        skipAuthInterceptor: true,
      }),

    listWifiConfigs: () => listAllWifiConfigs(),

    getWifiConfig: (cpeId) =>
      request<WifiConfiguration>(`/2.0/wifi-parameter/${encodeURIComponent(cpeId)}`),

    updateWifiConfig: (config) =>
      request<WifiConfiguration>("/2.0/wifi-parameter", {
        method: "PUT",
        body: config,
      }),
  };
}

async function safeJson(response: Response): Promise<unknown> {
  const text = await response.text();
  if (!text) return null;
  try {
    return JSON.parse(text);
  } catch {
    return text;
  }
}

function errorMessage(status: number, body: unknown): string {
  if (body && typeof body === "object") {
    const b = body as Record<string, unknown>;
    const m = b.message ?? b.detail ?? b.error;
    if (typeof m === "string" && m.length > 0) return m;
  }
  return `Request failed with status ${status}`;
}
