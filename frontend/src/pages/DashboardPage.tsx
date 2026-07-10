import { AppSidebar } from "@/components/app-sidebar";
import { SiteHeader } from "@/components/site-header";
import { WifiConfigTable } from "@/components/wifi-config-table";
import { SidebarInset, SidebarProvider } from "@/components/ui/sidebar";

/**
 * The dashboard shell (from `dashboard-01`): collapsible sidebar + top header +
 * the stat cards / WiFi config table as the page body.
 */
export function DashboardPage() {
  return (
    <SidebarProvider>
      <AppSidebar />
      <SidebarInset>
        <SiteHeader title="Dashboard" />
        <div className="flex-1 overflow-auto p-4 sm:p-6">
          <WifiConfigTable />
        </div>
      </SidebarInset>
    </SidebarProvider>
  );
}
