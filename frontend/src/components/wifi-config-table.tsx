import { useCallback, useEffect, useMemo, useState } from "react";
import {
  type ColumnDef,
  type ColumnFiltersState,
  flexRender,
  getCoreRowModel,
  getFilteredRowModel,
  getPaginationRowModel,
  useReactTable,
} from "@tanstack/react-table";
import { AlertCircle, Loader2, Search } from "lucide-react";
import { useApi, useAuth } from "@/context/AuthContext";
import { ApiError } from "@/lib/apiClient";
import {
  computeFreshness,
  ENCRYPTION_LABELS,
  ENCRYPTION_TYPES,
  WIFI_BANDS,
  WIFI_BAND_LABELS,
  type WifiConfigSummary,
} from "@/types/wifi";
import { SectionCards } from "@/components/section-cards";
import { WifiConfigEditDialog } from "@/components/wifi-config-edit-dialog";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from "@/components/ui/select";
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from "@/components/ui/table";

const ALL = "__all__";
const PAGE_SIZES = [10, 20, 50];

/**
 * Main screen: dashboard stat cards + the CPE WiFi-config table. Built on the
 * `dashboard-01` data-table mechanics (TanStack Table: column defs, filtering,
 * pagination). RBAC — the edit action column exists only for ADMIN; VIEWER never
 * sees an edit affordance (frontend-auth-react.md §6).
 */
export function WifiConfigTable() {
  const api = useApi();
  const { role } = useAuth();
  const isAdmin = role === "ADMIN";

  const [data, setData] = useState<WifiConfigSummary[]>([]);
  const [status, setStatus] = useState<"loading" | "ready" | "error">("loading");
  const [errorMsg, setErrorMsg] = useState<string | null>(null);

  const load = useCallback(() => {
    setStatus("loading");
    api
      .listWifiConfigs()
      .then((rows) => {
        setData(rows);
        setStatus("ready");
      })
      .catch((err) => {
        if (err instanceof ApiError && (err.status === 401 || err.status === 403)) {
          // Handled by the interceptor (redirect / toast); keep the table quiet.
          return;
        }
        setErrorMsg(err instanceof Error ? err.message : "Failed to load configurations");
        setStatus("error");
      });
  }, [api]);

  useEffect(() => load(), [load]);

  const [globalFilter, setGlobalFilter] = useState("");
  const [columnFilters, setColumnFilters] = useState<ColumnFiltersState>([]);

  const columns = useMemo<ColumnDef<WifiConfigSummary>[]>(() => {
    const base: ColumnDef<WifiConfigSummary>[] = [
      {
        accessorKey: "cpeId",
        header: "CPE ID",
        cell: ({ row }) => (
          <span className="font-mono text-xs">{row.original.cpeId}</span>
        ),
      },
      {
        accessorKey: "wifiBand",
        header: "Band",
        filterFn: "equals",
        cell: ({ row }) => WIFI_BAND_LABELS[row.original.wifiBand],
      },
      { accessorKey: "ssid", header: "SSID" },
      {
        accessorKey: "encryptionType",
        header: "Encryption",
        filterFn: "equals",
        cell: ({ row }) =>
          row.original.encryptionType
            ? ENCRYPTION_LABELS[row.original.encryptionType]
            : ENCRYPTION_LABELS.OPEN,
      },
      {
        id: "freshness",
        header: "Freshness",
        cell: ({ row }) => {
          const f = computeFreshness(row.original.lastSyncedAt);
          const variant = !f.known ? "secondary" : f.stale ? "warning" : "success";
          return <Badge variant={variant}>{f.label}</Badge>;
        },
      },
    ];

    if (isAdmin) {
      base.push({
        id: "actions",
        header: () => <span className="sr-only">Actions</span>,
        cell: ({ row }) => (
          <div className="flex justify-end">
            <WifiConfigEditDialog config={row.original} onSaved={load} />
          </div>
        ),
      });
    }
    return base;
  }, [isAdmin, load]);

  const table = useReactTable({
    data,
    columns,
    state: { globalFilter, columnFilters },
    onGlobalFilterChange: setGlobalFilter,
    onColumnFiltersChange: setColumnFilters,
    globalFilterFn: (row, _columnId, value) => {
      const q = String(value).toLowerCase().trim();
      if (!q) return true;
      const { cpeId, ssid } = row.original;
      return cpeId.toLowerCase().includes(q) || ssid.toLowerCase().includes(q);
    },
    getCoreRowModel: getCoreRowModel(),
    getFilteredRowModel: getFilteredRowModel(),
    getPaginationRowModel: getPaginationRowModel(),
    initialState: { pagination: { pageSize: 10 } },
  });

  const bandFilter =
    (table.getColumn("wifiBand")?.getFilterValue() as string | undefined) ?? ALL;
  const encFilter =
    (table.getColumn("encryptionType")?.getFilterValue() as string | undefined) ?? ALL;

  return (
    <div className="flex flex-col gap-6">
      <SectionCards configs={data} />

      <div className="flex flex-col gap-4">
        {/* Filters */}
        <div className="flex flex-col gap-2 sm:flex-row sm:items-center sm:justify-between">
          <div className="relative w-full sm:max-w-xs">
            <Search className="absolute left-2.5 top-1/2 size-4 -translate-y-1/2 text-muted-foreground" />
            <Input
              value={globalFilter}
              onChange={(e) => setGlobalFilter(e.target.value)}
              placeholder="Search CPE ID or SSID…"
              className="pl-8"
              aria-label="Search by CPE ID or SSID"
            />
          </div>

          <div className="flex gap-2">
            <Select
              items={[{ value: ALL, label: "All bands" }, ...WIFI_BANDS.map((v) => ({ value: v, label: WIFI_BAND_LABELS[v] }))]}
              value={bandFilter}
              onValueChange={(v) =>
                table.getColumn("wifiBand")?.setFilterValue(v === ALL ? undefined : v)
              }
            >
              <SelectTrigger className="w-[9rem]">
                <SelectValue />
              </SelectTrigger>
              <SelectContent>
                <SelectItem value={ALL}>All bands</SelectItem>
                {WIFI_BANDS.map((v) => (
                  <SelectItem key={v} value={v}>
                    {WIFI_BAND_LABELS[v]}
                  </SelectItem>
                ))}
              </SelectContent>
            </Select>

            <Select
              items={[{ value: ALL, label: "All encryption" }, ...ENCRYPTION_TYPES.map((v) => ({ value: v, label: ENCRYPTION_LABELS[v] }))]}
              value={encFilter}
              onValueChange={(v) =>
                table.getColumn("encryptionType")?.setFilterValue(v === ALL ? undefined : v)
              }
            >
              <SelectTrigger className="w-[12rem]">
                <SelectValue />
              </SelectTrigger>
              <SelectContent>
                <SelectItem value={ALL}>All encryption</SelectItem>
                {ENCRYPTION_TYPES.map((v) => (
                  <SelectItem key={v} value={v}>
                    {ENCRYPTION_LABELS[v]}
                  </SelectItem>
                ))}
              </SelectContent>
            </Select>
          </div>
        </div>

        {/* Table */}
        <div className="rounded-lg border">
          <Table>
            <TableHeader>
              {table.getHeaderGroups().map((hg) => (
                <TableRow key={hg.id}>
                  {hg.headers.map((header) => (
                    <TableHead key={header.id}>
                      {header.isPlaceholder
                        ? null
                        : flexRender(
                            header.column.columnDef.header,
                            header.getContext(),
                          )}
                    </TableHead>
                  ))}
                </TableRow>
              ))}
            </TableHeader>
            <TableBody>
              {status === "loading" && (
                <TableRow>
                  <TableCell colSpan={columns.length} className="h-24 text-center">
                    <span className="inline-flex items-center gap-2 text-muted-foreground">
                      <Loader2 className="size-4 animate-spin" /> Loading…
                    </span>
                  </TableCell>
                </TableRow>
              )}

              {status === "error" && (
                <TableRow>
                  <TableCell colSpan={columns.length} className="h-24 text-center">
                    <div className="inline-flex flex-col items-center gap-2 text-muted-foreground">
                      <span className="inline-flex items-center gap-2 text-destructive">
                        <AlertCircle className="size-4" /> {errorMsg}
                      </span>
                      <Button variant="outline" size="sm" onClick={load}>
                        Retry
                      </Button>
                    </div>
                  </TableCell>
                </TableRow>
              )}

              {status === "ready" && table.getRowModel().rows.length === 0 && (
                <TableRow>
                  <TableCell
                    colSpan={columns.length}
                    className="h-24 text-center text-muted-foreground"
                  >
                    No configurations match your filters.
                  </TableCell>
                </TableRow>
              )}

              {status === "ready" &&
                table.getRowModel().rows.map((row) => (
                  <TableRow key={row.id}>
                    {row.getVisibleCells().map((cell) => (
                      <TableCell key={cell.id}>
                        {flexRender(cell.column.columnDef.cell, cell.getContext())}
                      </TableCell>
                    ))}
                  </TableRow>
                ))}
            </TableBody>
          </Table>
        </div>

        {/* Pagination */}
        <div className="flex flex-col items-center gap-3 sm:flex-row sm:justify-between">
          <p className="text-sm text-muted-foreground">
            {table.getFilteredRowModel().rows.length} configuration(s)
          </p>
          <div className="flex items-center gap-4">
            <div className="flex items-center gap-2">
              <span className="text-sm text-muted-foreground">Rows per page</span>
              <Select
                items={PAGE_SIZES.map((s) => ({ value: String(s), label: String(s) }))}
                value={String(table.getState().pagination.pageSize)}
                onValueChange={(v) => table.setPageSize(Number(v))}
              >
                <SelectTrigger className="w-[4.5rem]">
                  <SelectValue />
                </SelectTrigger>
                <SelectContent>
                  {PAGE_SIZES.map((s) => (
                    <SelectItem key={s} value={String(s)}>
                      {s}
                    </SelectItem>
                  ))}
                </SelectContent>
              </Select>
            </div>
            <span className="text-sm text-muted-foreground">
              Page {table.getState().pagination.pageIndex + 1} of{" "}
              {table.getPageCount() || 1}
            </span>
            <div className="flex gap-2">
              <Button
                variant="outline"
                size="sm"
                onClick={() => table.previousPage()}
                disabled={!table.getCanPreviousPage()}
              >
                Previous
              </Button>
              <Button
                variant="outline"
                size="sm"
                onClick={() => table.nextPage()}
                disabled={!table.getCanNextPage()}
              >
                Next
              </Button>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}
