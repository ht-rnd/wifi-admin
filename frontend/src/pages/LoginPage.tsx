import { LoginForm } from "@/components/login-form";
import { ThemeToggle } from "@/components/theme-toggle";

export function LoginPage() {
  return (
    <div className="relative flex min-h-svh w-full items-center justify-center bg-muted/40 p-6">
      <ThemeToggle className="absolute right-4 top-4" />
      <LoginForm />
    </div>
  );
}
