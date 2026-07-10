import { describe, it, expect, vi } from "vitest";
import { createApiClient, ApiError } from "@/lib/apiClient";

const BASE = "http://api.test";

function makeClient(overrides: Partial<Parameters<typeof createApiClient>[0]> = {}) {
  return createApiClient({
    getToken: () => "tok",
    onUnauthorized: vi.fn(),
    onForbidden: vi.fn(),
    baseUrl: BASE,
    ...overrides,
  });
}

function jsonResponse(body: unknown, status = 200) {
  return new Response(JSON.stringify(body), {
    status,
    headers: { "Content-Type": "application/json" },
  });
}

describe("apiClient", () => {
  it("targets the versioned paginated list endpoint with a bearer token", async () => {
    // A single Spring Page (totalPages: 1) so aggregation stops after one call.
    const fetchMock = vi.fn().mockImplementation(async () =>
      jsonResponse({ content: [], totalPages: 1, totalElements: 0, number: 0, size: 100 }),
    );
    vi.stubGlobal("fetch", fetchMock);

    await makeClient().listWifiConfigs();

    const [url, init] = fetchMock.mock.calls[0];
    const parsed = new URL(String(url));
    expect(parsed.origin + parsed.pathname).toBe(`${BASE}/2.0/wifi-parameter`);
    expect(parsed.searchParams.get("page")).toBe("0");
    expect(parsed.searchParams.get("size")).toBeTruthy();
    expect(init.method).toBe("GET");
    expect(init.headers.Authorization).toBe("Bearer tok");
  });

  it("aggregates every page of the paginated list into one array", async () => {
    const rowsFor = (page: number) => [
      { cpeId: `CPE-${page}`, wifiBand: "BAND_5_GHZ", ssid: "s", encryptionType: "OPEN", lastSyncedAt: null },
    ];
    const fetchMock = vi.fn().mockImplementation(async (input: string) => {
      const page = Number(new URL(String(input)).searchParams.get("page"));
      return jsonResponse({
        content: rowsFor(page),
        totalPages: 3,
        totalElements: 3,
        number: page,
        size: 1,
      });
    });
    vi.stubGlobal("fetch", fetchMock);

    const all = await makeClient().listWifiConfigs();

    // Page 0 read first, then pages 1 and 2 fetched and concatenated.
    expect(fetchMock).toHaveBeenCalledTimes(3);
    expect(all.map((r) => r.cpeId)).toEqual(["CPE-0", "CPE-1", "CPE-2"]);
  });

  it("accepts the backend stable page response shape", async () => {
    const fetchMock = vi.fn().mockResolvedValue(
      jsonResponse({
        content: [
          {
            cpeId: "CPE_001",
            wifiBand: "BAND_2_4_GHZ",
            ssid: "Office",
            encryptionType: "WPA2_PSK",
            lastSyncedAt: "2026-01-01T00:00:00Z",
          },
        ],
        totalElements: 1,
        totalPages: 1,
        number: 0,
        size: 100,
        numberOfElements: 1,
        first: true,
        last: true,
      }),
    );
    vi.stubGlobal("fetch", fetchMock);

    const rows = await makeClient().listWifiConfigs();

    expect(rows).toHaveLength(1);
    expect(rows[0].cpeId).toBe("CPE_001");
  });

  it("GET/PUT hit the /2.0 paths, never the legacy unversioned ones", async () => {
    // A fresh Response per call — a body can only be read once.
    const fetchMock = vi.fn().mockImplementation(async () => jsonResponse({}));
    vi.stubGlobal("fetch", fetchMock);
    const api = makeClient();

    await api.getWifiConfig("CPE001");
    await api.updateWifiConfig({
      cpeId: "CPE001",
      wifiBand: "BAND_5_GHZ",
      ssid: "x",
      encryptionType: "OPEN",
      password: null,
    });

    const urls = fetchMock.mock.calls.map((c) => String(c[0]));
    expect(urls).toEqual([
      `${BASE}/2.0/wifi-parameter/CPE001`,
      `${BASE}/2.0/wifi-parameter`,
    ]);
    // Every data request must go through the /2.0 prefix (never a legacy path).
    for (const u of urls) {
      expect(u).toContain("/2.0/wifi-parameter");
    }
    expect(fetchMock.mock.calls[1][1].method).toBe("PUT");
  });

  it("routes 401 to onUnauthorized and 403 to onForbidden", async () => {
    const onUnauthorized = vi.fn();
    const onForbidden = vi.fn();

    vi.stubGlobal("fetch", vi.fn().mockResolvedValue(jsonResponse({}, 401)));
    await expect(
      makeClient({ onUnauthorized }).getWifiConfig("x"),
    ).rejects.toBeInstanceOf(ApiError);
    expect(onUnauthorized).toHaveBeenCalledOnce();

    vi.stubGlobal("fetch", vi.fn().mockResolvedValue(jsonResponse({}, 403)));
    await expect(
      makeClient({ onForbidden }).updateWifiConfig({
        cpeId: "x",
        wifiBand: "BAND_5_GHZ",
        ssid: "s",
        encryptionType: "OPEN",
        password: null,
      }),
    ).rejects.toBeInstanceOf(ApiError);
    expect(onForbidden).toHaveBeenCalledOnce();
  });

  it("posts login to /auth/login and does NOT trigger the 401 interceptor", async () => {
    const onUnauthorized = vi.fn();
    vi.stubGlobal(
      "fetch",
      vi.fn().mockResolvedValue(jsonResponse({ message: "bad" }, 401)),
    );

    await expect(makeClient({ onUnauthorized }).login("u", "p")).rejects.toBeInstanceOf(
      ApiError,
    );
    // A failed login must be handled inline on the page, not as a session expiry.
    expect(onUnauthorized).not.toHaveBeenCalled();
  });

  it("login returns token + role on success and targets /auth/login", async () => {
    const fetchMock = vi
      .fn()
      .mockResolvedValue(jsonResponse({ token: "abc", role: "ADMIN" }));
    vi.stubGlobal("fetch", fetchMock);

    const result = await makeClient().login("admin", "admin123");

    expect(result).toEqual({ token: "abc", role: "ADMIN" });
    expect(String(fetchMock.mock.calls[0][0])).toBe(`${BASE}/auth/login`);
    expect(fetchMock.mock.calls[0][1].method).toBe("POST");
  });
});
