import { describe, it, expect } from "vitest";
import { screen, waitFor } from "@testing-library/react";
import { WifiConfigTable } from "@/components/wifi-config-table";
import { renderAuthed } from "@/test/utils";

describe("WifiConfigTable RBAC", () => {
  it("renders an edit action per row for ADMIN", async () => {
    renderAuthed(<WifiConfigTable />, "ADMIN");

    // Rows load after login resolves.
    await waitFor(() => expect(screen.getByText("Home-2G")).toBeInTheDocument());

    expect(screen.getByLabelText("Edit CPE001")).toBeInTheDocument();
    expect(screen.getByLabelText("Edit CPE002")).toBeInTheDocument();
  });

  it("renders NO edit action for VIEWER (absent, not merely disabled)", async () => {
    renderAuthed(<WifiConfigTable />, "VIEWER");

    await waitFor(() => expect(screen.getByText("Home-2G")).toBeInTheDocument());

    expect(screen.queryByLabelText("Edit CPE001")).not.toBeInTheDocument();
    expect(screen.queryByLabelText("Edit CPE002")).not.toBeInTheDocument();
  });
});
