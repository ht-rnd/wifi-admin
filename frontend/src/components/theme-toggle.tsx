import { Moon, Sun } from "lucide-react";
import { Button } from "@/components/ui/button";
import { useTheme } from "@/context/ThemeContext";

/** Dark/light switch. Shows the icon of the mode you'd switch *to*. */
export function ThemeToggle({ className }: { className?: string }) {
  const { theme, toggle } = useTheme();
  const toLight = theme === "dark";
  return (
    <Button
      variant="ghost"
      size="icon"
      className={className}
      onClick={toggle}
      aria-label={toLight ? "Switch to light mode" : "Switch to dark mode"}
      title={toLight ? "Switch to light mode" : "Switch to dark mode"}
    >
      {toLight ? <Sun className="size-4" /> : <Moon className="size-4" />}
    </Button>
  );
}
