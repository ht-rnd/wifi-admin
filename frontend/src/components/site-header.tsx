import { SidebarTrigger } from "@/components/ui/sidebar";
import { ThemeToggle } from "@/components/theme-toggle";

/**
 * Top bar of the dashboard shell (from `dashboard-01`'s `site-header`): the
 * sidebar toggle, the current page title, and the dark/light switch.
 */
export function SiteHeader({ title }: { title: string }) {
  return (
    <header className="flex h-14 shrink-0 items-center gap-2 border-b px-4">
      <SidebarTrigger />
      <div className="mx-1 h-5 w-px bg-border" />
      <h1 className="text-sm font-medium">{title}</h1>
      <ThemeToggle className="ml-auto" />
    </header>
  );
}
