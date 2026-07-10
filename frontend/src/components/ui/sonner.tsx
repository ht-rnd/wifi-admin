import { Toaster as SonnerToaster } from "sonner";

/**
 * App-wide toast host. Single source of toast styling so auth (session expired /
 * forbidden) and table (validation / platform) errors share one visual language.
 */
export function Toaster() {
  return (
    <SonnerToaster
      position="bottom-right"
      richColors
      closeButton
      toastOptions={{
        classNames: {
          toast:
            "group rounded-md border bg-background text-foreground shadow-lg",
        },
      }}
    />
  );
}

export { toast } from "sonner";
