import { NavLink } from "react-router";

type NavItem = {
  to: string;
  label: string;
};

const navItems: NavItem[] = [
    { to: "/", label: "Home" },
    { to: "/parameter-get", label: "Get" },
    { to: "/parameter-update", label: "Update" },
];

export function Sidebar() {
  return (
    <aside className="flex h-screen w-56 shrink-0 flex-col border-r border-gray-200 bg-white dark:border-gray-800 dark:bg-gray-950">
      <div className="px-4 py-5">
        <span className="text-lg font-semibold text-gray-900 dark:text-gray-100">
          WiFi Admin
        </span>
      </div>
      <nav className="flex-1 space-y-1 px-2">
        {navItems.map(({ to, label }) => (
          <NavLink
            key={to}
            to={to}
            end
            className={({ isActive }) =>
              [
                "block rounded-lg px-3 py-2 text-sm font-medium transition-colors",
                isActive
                  ? "bg-blue-50 text-blue-700 dark:bg-blue-950 dark:text-blue-400"
                  : "text-gray-700 hover:bg-gray-100 dark:text-gray-300 dark:hover:bg-gray-900",
              ].join(" ")
            }
          >
            {label}
          </NavLink>
        ))}
      </nav>
    </aside>
  );
}