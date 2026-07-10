import { useEffect, useState } from "react";
import { Controller, useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { z } from "zod";
import { Loader2, Pencil } from "lucide-react";
import { useApi } from "@/context/AuthContext";
import { ApiError } from "@/lib/apiClient";
import { toast } from "@/components/ui/sonner";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
  DialogTrigger,
} from "@/components/ui/dialog";
import {
  AlertDialog,
  AlertDialogClose,
  AlertDialogContent,
  AlertDialogDescription,
  AlertDialogFooter,
  AlertDialogHeader,
  AlertDialogTitle,
} from "@/components/ui/alert-dialog";
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from "@/components/ui/select";
import {
  ENCRYPTION_LABELS,
  ENCRYPTION_TYPES,
  WIFI_BANDS,
  WIFI_BAND_LABELS,
  isPreSharedKey,
  requiresPassword,
  type EncryptionType,
  type WifiConfigSummary,
  type WifiConfiguration,
} from "@/types/wifi";

const editSchema = z
  .object({
    wifiBand: z.enum(WIFI_BANDS),
    ssid: z.string().min(1, "SSID is required").max(32, "Max 32 characters"),
    encryptionType: z.enum(ENCRYPTION_TYPES),
    password: z.string().max(63, "Max 63 characters"),
  })
  .superRefine((val, ctx) => {
    // Mirrors the backend WifiConfigValidator cross-field rule.
    if (requiresPassword(val.encryptionType)) {
      if (val.password.length === 0) {
        ctx.addIssue({
          code: "custom",
          path: ["password"],
          message: "Password is required for this encryption type",
        });
      } else if (
        isPreSharedKey(val.encryptionType) &&
        (val.password.length < 8 || val.password.length > 63)
      ) {
        ctx.addIssue({
          code: "custom",
          path: ["password"],
          message: "WPA pre-shared key must be 8–63 characters",
        });
      }
    }
  });

type EditValues = z.infer<typeof editSchema>;

const BAND_ITEMS = WIFI_BANDS.map((v) => ({ value: v, label: WIFI_BAND_LABELS[v] }));
const ENCRYPTION_ITEMS = ENCRYPTION_TYPES.map((v) => ({
  value: v,
  label: ENCRYPTION_LABELS[v],
}));

/**
 * ADMIN-only modal editor for a single CPE config (rendered by the table only for
 * ADMIN — see frontend-auth-react.md §6). Editing is a modal `Dialog`, never inline.
 * On open it fetches the full config (the list omits the password) to prefill the
 * form; if the password is changed, `Save` first requires an `AlertDialog` confirm
 * before the PUT. All composition triggers use the Base UI `render` prop.
 */
export function WifiConfigEditDialog({
  config,
  onSaved,
}: {
  config: WifiConfigSummary;
  onSaved: () => void;
}) {
  const api = useApi();
  const [open, setOpen] = useState(false);
  const [loading, setLoading] = useState(false);
  const [saving, setSaving] = useState(false);
  const [confirmOpen, setConfirmOpen] = useState(false);
  const [originalPassword, setOriginalPassword] = useState("");

  const {
    control,
    register,
    handleSubmit,
    reset,
    watch,
    setValue,
    getValues,
    formState: { errors },
  } = useForm<EditValues>({
    resolver: zodResolver(editSchema),
    defaultValues: {
      wifiBand: config.wifiBand,
      ssid: config.ssid,
      encryptionType: config.encryptionType ?? "OPEN",
      password: "",
    },
  });

  const encryptionType = watch("encryptionType");
  const passwordDisabled = !requiresPassword(encryptionType);

  // Fetch the full config (incl. password) when the dialog opens, to prefill.
  useEffect(() => {
    if (!open) return;
    let cancelled = false;
    setLoading(true);
    api
      .getWifiConfig(config.cpeId)
      .then((full) => {
        if (cancelled) return;
        const pw = full.password ?? "";
        setOriginalPassword(pw);
        reset({
          wifiBand: full.wifiBand,
          ssid: full.ssid,
          encryptionType: full.encryptionType ?? "OPEN",
          password: pw,
        });
      })
      .catch((err) => {
        if (cancelled) return;
        // 401/403 already surfaced by the interceptor; avoid a duplicate toast.
        if (!(err instanceof ApiError && (err.status === 401 || err.status === 403))) {
          toast.error(err instanceof Error ? err.message : "Failed to load configuration");
        }
        setOpen(false);
      })
      .finally(() => !cancelled && setLoading(false));
    return () => {
      cancelled = true;
    };
  }, [open, api, config.cpeId, reset]);

  // Clear the password field when switching to a mode that has no password.
  useEffect(() => {
    if (passwordDisabled && getValues("password") !== "") {
      setValue("password", "", { shouldValidate: true });
    }
  }, [passwordDisabled, getValues, setValue]);

  async function persist(values: EditValues) {
    setSaving(true);
    try {
      const payload: WifiConfiguration = {
        cpeId: config.cpeId,
        wifiBand: values.wifiBand,
        ssid: values.ssid,
        encryptionType: values.encryptionType,
        password: requiresPassword(values.encryptionType) ? values.password : null,
      };
      await api.updateWifiConfig(payload);
      toast.success(`Saved configuration for ${config.cpeId}`);
      setOpen(false);
      onSaved();
    } catch (err) {
      if (!(err instanceof ApiError && (err.status === 401 || err.status === 403))) {
        toast.error(err instanceof Error ? err.message : "Failed to save configuration");
      }
    } finally {
      setSaving(false);
      setConfirmOpen(false);
    }
  }

  const onValid = (values: EditValues) => {
    const passwordChanged = values.password !== originalPassword;
    if (passwordChanged) {
      // Defer the PUT behind an explicit confirmation.
      setConfirmOpen(true);
      return;
    }
    void persist(values);
  };

  return (
    <Dialog open={open} onOpenChange={setOpen}>
      <DialogTrigger
        render={
          <Button variant="ghost" size="icon" aria-label={`Edit ${config.cpeId}`}>
            <Pencil className="size-4" />
          </Button>
        }
      />
      <DialogContent className="max-w-md">
        <DialogHeader>
          <DialogTitle>Edit WiFi configuration</DialogTitle>
          <DialogDescription>
            CPE <span className="font-mono">{config.cpeId}</span>
          </DialogDescription>
        </DialogHeader>

        {loading ? (
          <div className="flex items-center justify-center py-10 text-muted-foreground">
            <Loader2 className="size-5 animate-spin" />
          </div>
        ) : (
          <form onSubmit={handleSubmit(onValid)} noValidate className="grid gap-4">
            <div className="grid gap-2">
              <Label>WiFi band</Label>
              <Controller
                control={control}
                name="wifiBand"
                render={({ field }) => (
                  <Select
                    items={BAND_ITEMS}
                    value={field.value}
                    onValueChange={(v) => field.onChange(v)}
                  >
                    <SelectTrigger>
                      <SelectValue />
                    </SelectTrigger>
                    <SelectContent>
                      {BAND_ITEMS.map((it) => (
                        <SelectItem key={it.value} value={it.value}>
                          {it.label}
                        </SelectItem>
                      ))}
                    </SelectContent>
                  </Select>
                )}
              />
            </div>

            <div className="grid gap-2">
              <Label htmlFor="ssid">SSID</Label>
              <Input
                id="ssid"
                aria-invalid={errors.ssid ? true : undefined}
                {...register("ssid")}
              />
              {errors.ssid && (
                <p className="text-sm text-destructive">{errors.ssid.message}</p>
              )}
            </div>

            <div className="grid gap-2">
              <Label>Encryption</Label>
              <Controller
                control={control}
                name="encryptionType"
                render={({ field }) => (
                  <Select
                    items={ENCRYPTION_ITEMS}
                    value={field.value}
                    onValueChange={(v) => field.onChange(v as EncryptionType)}
                  >
                    <SelectTrigger>
                      <SelectValue />
                    </SelectTrigger>
                    <SelectContent>
                      {ENCRYPTION_ITEMS.map((it) => (
                        <SelectItem key={it.value} value={it.value}>
                          {it.label}
                        </SelectItem>
                      ))}
                    </SelectContent>
                  </Select>
                )}
              />
            </div>

            <div className="grid gap-2">
              <Label htmlFor="password">Password</Label>
              <Input
                id="password"
                type="password"
                autoComplete="new-password"
                disabled={passwordDisabled}
                placeholder={passwordDisabled ? "Not required for open network" : undefined}
                aria-invalid={errors.password ? true : undefined}
                {...register("password")}
              />
              {errors.password && (
                <p className="text-sm text-destructive">{errors.password.message}</p>
              )}
            </div>

            <DialogFooter>
              <Button
                type="button"
                variant="outline"
                onClick={() => setOpen(false)}
                disabled={saving}
              >
                Cancel
              </Button>
              <Button type="submit" disabled={saving}>
                {saving && <Loader2 className="size-4 animate-spin" />}
                Save
              </Button>
            </DialogFooter>
          </form>
        )}
      </DialogContent>

      {/* Nested confirmation, shown only when the password was changed. */}
      <AlertDialog open={confirmOpen} onOpenChange={setConfirmOpen}>
        <AlertDialogContent>
          <AlertDialogHeader>
            <AlertDialogTitle>Change the WiFi password?</AlertDialogTitle>
            <AlertDialogDescription>
              This will replace the pre-shared key on CPE{" "}
              <span className="font-mono">{config.cpeId}</span>. Any device using the
              old password will need to reconnect.
            </AlertDialogDescription>
          </AlertDialogHeader>
          <AlertDialogFooter>
            <AlertDialogClose
              render={
                <Button variant="outline" disabled={saving}>
                  Cancel
                </Button>
              }
            />
            {/* Confirm keeps the alert open until the PUT resolves (persist closes it). */}
            <Button
              variant="destructive"
              disabled={saving}
              onClick={() => void persist(getValues())}
            >
              {saving && <Loader2 className="size-4 animate-spin" />}
              Save new password
            </Button>
          </AlertDialogFooter>
        </AlertDialogContent>
      </AlertDialog>
    </Dialog>
  );
}
