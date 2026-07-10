import { describe, it, expect, vi } from "vitest";
import { MemoryRouter } from "react-router-dom";
import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { AuthProvider, useAuth } from "@/context/AuthContext";

function Consumer() {
  const { isAuthenticated, role, username, login } = useAuth();
  return (
    <div>
      <span data-testid="authed">{String(isAuthenticated)}</span>
      <span data-testid="role">{role ?? "none"}</span>
      <span data-testid="username">{username ?? "none"}</span>
      <button onClick={() => void login("admin", "admin123").catch(() => {})}>
        login
      </button>
    </div>
  );
}

function renderConsumer() {
  return render(
    <MemoryRouter>
      <AuthProvider>
        <Consumer />
      </AuthProvider>
    </MemoryRouter>,
  );
}

describe("AuthContext", () => {
  it("starts unauthenticated", () => {
    renderConsumer();
    expect(screen.getByTestId("authed")).toHaveTextContent("false");
    expect(screen.getByTestId("role")).toHaveTextContent("none");
  });

  it("a successful login stores token + role and marks the session authenticated", async () => {
    vi.stubGlobal(
      "fetch",
      vi.fn().mockResolvedValue(
        new Response(JSON.stringify({ token: "t", role: "VIEWER" }), {
          status: 200,
          headers: { "Content-Type": "application/json" },
        }),
      ),
    );
    renderConsumer();
    await userEvent.click(screen.getByText("login"));

    await waitFor(() =>
      expect(screen.getByTestId("authed")).toHaveTextContent("true"),
    );
    expect(screen.getByTestId("role")).toHaveTextContent("VIEWER");
    expect(screen.getByTestId("username")).toHaveTextContent("admin");
  });

  it("a failed login leaves the session unauthenticated", async () => {
    vi.stubGlobal(
      "fetch",
      vi.fn().mockResolvedValue(
        new Response(JSON.stringify({ message: "invalid" }), { status: 401 }),
      ),
    );
    renderConsumer();
    await userEvent.click(screen.getByText("login"));

    // Give the rejected promise a tick to settle, then assert nothing changed.
    await Promise.resolve();
    expect(screen.getByTestId("authed")).toHaveTextContent("false");
    expect(screen.getByTestId("role")).toHaveTextContent("none");
  });
});
