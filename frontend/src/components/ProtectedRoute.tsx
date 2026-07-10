import { Navigate, Outlet, useLocation } from "react-router-dom";
import { useAuth } from "@/context/AuthContext";
import type { ReactNode } from "react";

/**
 * Gate for authenticated routes. Unauthenticated visitors are redirected to
 * `/login`. There is intentionally no per-role restriction here — ADMIN and
 * VIEWER share the same route; the role difference lives *inside* the table
 * (edit affordances are gated there, see WifiConfigTable / frontend-auth-react.md §6).
 */
export function ProtectedRoute({ children }: { children?: ReactNode }) {
  const { isAuthenticated } = useAuth();
  const location = useLocation();

  if (!isAuthenticated) {
    return <Navigate to="/login" replace state={{ from: location }} />;
  }

  return children ? <>{children}</> : <Outlet />;
}
