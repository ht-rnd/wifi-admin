import { LayoutDashboard, Wifi } from "lucide-react";
import {
  Sidebar,
  SidebarContent,
  SidebarFooter,
  SidebarGroup,
  SidebarGroupLabel,
  SidebarHeader,
  SidebarMenu,
  SidebarMenuButton,
  SidebarMenuItem,
} from "@/components/ui/sidebar";
import { NavUser } from "@/components/nav-user";

/**
 * App sidebar, adapted from `dashboard-01`. The block's demo items (Lifecycle,
 * Analytics, Projects, Team, Documents, Settings/Search/Get Help, Quick Create)
 * are removed — none map to this app. Only the real destination remains:
 * Dashboard (stats + WiFi config table). The footer user area is `NavUser`.
 */
export function AppSidebar() {
  return (
    <Sidebar>
      <SidebarHeader>
        <div className="flex items-center gap-2 px-1 py-1.5">
          <span className="flex size-8 items-center justify-center rounded-lg bg-sidebar-primary text-sidebar-primary-foreground">
            <Wifi className="size-4" />
          </span>
          <span className="grid leading-tight">
            <span className="text-sm font-semibold">WiFi Admin</span>
            <span className="text-xs text-sidebar-foreground/60">CPE configuration</span>
          </span>
        </div>
      </SidebarHeader>

      <SidebarContent>
        <SidebarGroup>
          <SidebarGroupLabel>Platform</SidebarGroupLabel>
          <SidebarMenu>
            <SidebarMenuItem>
              <SidebarMenuButton isActive>
                <LayoutDashboard />
                Dashboard
              </SidebarMenuButton>
            </SidebarMenuItem>
          </SidebarMenu>
        </SidebarGroup>
      </SidebarContent>

      <SidebarFooter>
        <NavUser />
      </SidebarFooter>
    </Sidebar>
  );
}
