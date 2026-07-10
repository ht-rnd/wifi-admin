import { useEffect } from "react";
import type { ReactNode } from "react";
import { MemoryRouter } from "react-router-dom";
import { render } from "@testing-library/react";
import { vi } from "vitest";
import { AuthProvider, useAuth } from "@/context/AuthContext";
import type { Role } from "@/context/AuthContext";
import type { WifiConfigSummary, WifiConfiguration } from "@/types/wifi";

/** A recent (fresh) instant, and a stale one, for freshness-dependent assertions. */
export const FRESH = new Date(Date.now() - 2 * 3_600_000).toISOString();
export const STALE = new Date(Date.now() - 48 * 3_600_000).toISOString();

export const SAMPLE_ROWS: WifiConfigSummary[] = [
  {
    cpeId: "CPE001",
    wifiBand: "BAND_2_4_GHZ",
    ssid: "Home-2G",
    encryptionType: "WPA2_PSK",
    lastSyncedAt: FRESH,
  },
  {
    cpeId: "CPE002",
    wifiBand: "BAND_5_GHZ",
    ssid: "Home-5G",
    encryptionType: "OPEN",
    lastSyncedAt: STALE,
  },
];

export const SAMPLE_FULL: WifiConfiguration = {
  cpeId: "CPE001",
  wifiBand: "BAND_2_4_GHZ",
  ssid: "Home-2G",
  encryptionType: "WPA2_PSK",
  password: "supersecret",
};

/**
 * Installs a `fetch` mock covering the endpoints the app calls, and returns the
 * spy so tests can assert on URLs/methods. `/auth/login` echoes the requested role.
 */
export function stubApiFetch(role: Role = "ADMIN") {
  const json = (body: unknown) =>
    new Response(JSON.stringify(body), {
      status: 200,
      headers: { "Content-Type": "application/json" },
    });

  const fetchMock = vi.fn(async (input: RequestInfo | URL) => {
    const { pathname } = new URL(String(input), "http://localhost");
    if (pathname === "/auth/login") {
      return json({ token: "test-token", role });
    }
    if (pathname === "/2.0/wifi-parameter") {
      // Spring Page shape — one page containing all sample rows.
      return json({
        content: SAMPLE_ROWS,
        totalPages: 1,
        totalElements: SAMPLE_ROWS.length,
        number: 0,
        size: 100,
      });
    }
    if (pathname.startsWith("/2.0/wifi-parameter/")) {
      return json(SAMPLE_FULL);
    }
    return json({});
  });
  vi.stubGlobal("fetch", fetchMock);
  return fetchMock;
}

/** Logs in on mount (via the real AuthContext) and renders children once authed. */
function LoginGate({ children }: { children: ReactNode }) {
  const { isAuthenticated, login } = useAuth();
  useEffect(() => {
    void login("admin", "admin123").catch(() => {});
  }, [login]);
  return isAuthenticated ? <>{children}</> : null;
}

/** Renders `ui` inside a router + AuthProvider, already logged in as `role`. */
export function renderAuthed(ui: ReactNode, role: Role = "ADMIN") {
  const fetchMock = stubApiFetch(role);
  const result = render(
    <MemoryRouter initialEntries={["/"]}>
      <AuthProvider>
        <LoginGate>{ui}</LoginGate>
      </AuthProvider>
    </MemoryRouter>,
  );
  return { ...result, fetchMock };
}
