import {
  createContext,
  useCallback,
  useContext,
  useMemo,
  useRef,
  useState,
  type ReactNode,
} from "react";
import { useNavigate } from "react-router-dom";
import { createApiClient, type ApiClient } from "@/lib/apiClient";
import { toast } from "@/components/ui/sonner";

export type Role = "ADMIN" | "VIEWER";

interface AuthState {
  token: string | null;
  role: Role | null;
  /** Username from the login form — kept for the toolbar/sidebar user indicator. */
  username: string | null;
}

interface AuthContextValue extends AuthState {
  isAuthenticated: boolean;
  login: (username: string, password: string) => Promise<void>;
  logout: () => void;
  /** HTTP client, pre-wired with the current token and the 401/403 interceptors. */
  api: ApiClient;
}

const AuthContext = createContext<AuthContextValue | null>(null);

const EMPTY: AuthState = { token: null, role: null, username: null };

/**
 * Auth provider.
 *
 * SECURITY TRADEOFF: token and role live in React state (memory) only — never in
 * localStorage/sessionStorage, which are readable by any injected script (XSS). The
 * cost is that a page refresh drops the session and requires re-login. A production
 * build would instead have the backend set an httpOnly, Secure cookie the JS can't
 * read (documented as future work in the README).
 */
export function AuthProvider({ children }: { children: ReactNode }) {
  const [state, setState] = useState<AuthState>(EMPTY);
  const navigate = useNavigate();

  // The client reads the token per-request; a ref avoids rebuilding the client on
  // every token change and avoids a stale closure inside the interceptors.
  const tokenRef = useRef<string | null>(null);

  const clear = useCallback(() => {
    tokenRef.current = null;
    setState(EMPTY);
  }, []);

  const api = useMemo(
    () =>
      createApiClient({
        getToken: () => tokenRef.current,
        onUnauthorized: () => {
          clear();
          navigate("/login", { replace: true });
          toast.error("Session expired, please log in again.");
        },
        onForbidden: () => {
          toast.error("You don't have permission for this action.");
        },
      }),
    [clear, navigate],
  );

  const login = useCallback(
    async (username: string, password: string) => {
      // Let failures propagate — LoginPage renders them as an inline form error.
      const { token, role } = await api.login(username, password);
      tokenRef.current = token;
      setState({ token, role, username });
    },
    [api],
  );

  const logout = useCallback(() => {
    clear();
    navigate("/login", { replace: true });
  }, [clear, navigate]);

  const value = useMemo<AuthContextValue>(
    () => ({
      ...state,
      isAuthenticated: state.token != null,
      login,
      logout,
      api,
    }),
    [state, login, logout, api],
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

// eslint-disable-next-line react-refresh/only-export-components
export function useAuth(): AuthContextValue {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error("useAuth must be used within an <AuthProvider>");
  return ctx;
}

/** Convenience accessor for the pre-wired HTTP client. */
// eslint-disable-next-line react-refresh/only-export-components
export function useApi(): ApiClient {
  return useAuth().api;
}
