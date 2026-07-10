import { useEffect, useRef, useState } from "react";
import { ChevronsUpDown, LogOut, UserRound } from "lucide-react";
import { useAuth } from "@/context/AuthContext";
import { Badge } from "@/components/ui/badge";
import { cn } from "@/lib/utils";

/**
 * Sidebar footer user area: shows the logged-in username + role badge (from
 * `useAuth()`, replacing the block's placeholder "shadcn / m@example.com") and a
 * dropdown with a Log out action. Self-contained popover (click-outside to close).
 */
export function NavUser() {
  const { username, role, logout } = useAuth();
  const [open, setOpen] = useState(false);
  const ref = useRef<HTMLDivElement>(null);

  useEffect(() => {
    if (!open) return;
    const onClick = (e: MouseEvent) => {
      if (ref.current && !ref.current.contains(e.target as Node)) setOpen(false);
    };
    const onKey = (e: KeyboardEvent) => e.key === "Escape" && setOpen(false);
    document.addEventListener("mousedown", onClick);
    document.addEventListener("keydown", onKey);
    return () => {
      document.removeEventListener("mousedown", onClick);
      document.removeEventListener("keydown", onKey);
    };
  }, [open]);

  return (
    <div ref={ref} className="relative">
      <button
        type="button"
        aria-haspopup="menu"
        aria-expanded={open}
        onClick={() => setOpen((o) => !o)}
        className="flex w-full items-center gap-2 rounded-md p-2 text-left text-sm transition-colors hover:bg-sidebar-accent hover:text-sidebar-accent-foreground"
      >
        <span className="flex size-8 shrink-0 items-center justify-center rounded-full bg-sidebar-accent text-sidebar-accent-foreground">
          <UserRound className="size-4" />
        </span>
        <span className="grid min-w-0 flex-1">
          <span className="truncate font-medium">{username ?? "Unknown user"}</span>
          <span className="truncate text-xs text-sidebar-foreground/60">
            {role ?? "—"}
          </span>
        </span>
        <ChevronsUpDown className="size-4 opacity-60" />
      </button>

      {open && (
        <div
          role="menu"
          className="absolute bottom-full left-0 z-50 mb-2 w-full min-w-52 overflow-hidden rounded-md border bg-popover p-1 text-popover-foreground shadow-md"
        >
          <div className="flex items-center gap-2 px-2 py-1.5">
            <span className="grid min-w-0 flex-1">
              <span className="truncate text-sm font-medium">
                {username ?? "Unknown user"}
              </span>
            </span>
            <Badge variant="secondary">{role ?? "—"}</Badge>
          </div>
          <div className="my-1 h-px bg-border" />
          <button
            type="button"
            role="menuitem"
            onClick={logout}
            className={cn(
              "flex w-full items-center gap-2 rounded-sm px-2 py-1.5 text-left text-sm",
              "transition-colors hover:bg-accent hover:text-accent-foreground",
            )}
          >
            <LogOut className="size-4" />
            Log out
          </button>
        </div>
      )}
    </div>
  );
}
