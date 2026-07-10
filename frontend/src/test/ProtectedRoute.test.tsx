import { describe, it, expect } from "vitest";
import { MemoryRouter, Route, Routes } from "react-router-dom";
import { render, screen, waitFor } from "@testing-library/react";
import { AuthProvider } from "@/context/AuthContext";
import { ProtectedRoute } from "@/components/ProtectedRoute";
import { renderAuthed } from "@/test/utils";

function Routed() {
  return (
    <Routes>
      <Route path="/login" element={<div>login page</div>} />
      <Route element={<ProtectedRoute />}>
        <Route path="/" element={<div>secret dashboard</div>} />
      </Route>
    </Routes>
  );
}

describe("ProtectedRoute", () => {
  it("redirects an unauthenticated visitor to /login", () => {
    render(
      <MemoryRouter initialEntries={["/"]}>
        <AuthProvider>
          <Routed />
        </AuthProvider>
      </MemoryRouter>,
    );
    expect(screen.getByText("login page")).toBeInTheDocument();
    expect(screen.queryByText("secret dashboard")).not.toBeInTheDocument();
  });

  it("renders the protected route once authenticated", async () => {
    // renderAuthed logs in first, then mounts the children.
    renderAuthed(<Routed />, "ADMIN");
    await waitFor(() =>
      expect(screen.getByText("secret dashboard")).toBeInTheDocument(),
    );
  });
});
