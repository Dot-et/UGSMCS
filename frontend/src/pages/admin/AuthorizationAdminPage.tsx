import { useEffect, useState } from "react";
import { listRules, setRule } from "@/api/rules";
import type { AuthorizationRule } from "@/types/api";
import { Card } from "@/components/Card";
import { Table } from "@/components/Table";
import type { Column } from "@/components/Table";
import { Badge } from "@/components/Badge";
import { EmptyState } from "@/components/EmptyState";
import { useToast } from "@/components/Toast";

export function AuthorizationAdminPage() {
  const [rows, setRows] = useState<AuthorizationRule[]>([]);
  const [loading, setLoading] = useState(false);
  const [busyId, setBusyId] = useState<number | null>(null);
  const toast = useToast();

  async function load() {
    setLoading(true);
    try { setRows(await listRules()); }
    catch (e: any) { toast.error(e?.message ?? "Failed to load rules"); }
    finally { setLoading(false); }
  }
  useEffect(() => { load(); /* eslint-disable-next-line */ }, []);

  async function toggle(rule: AuthorizationRule) {
    setBusyId(rule.categoryId);
    try {
      const updated = await setRule(rule.categoryId, { authorizationRequired: !rule.authorizationRequired });
      setRows((prev) => prev.map((r) => (r.categoryId === updated.categoryId ? updated : r)));
      toast.success(`Authorization ${updated.authorizationRequired ? "required" : "not required"} for ${rule.categoryName}`);
    } catch (e: any) { toast.error(e?.message ?? "Update failed"); }
    finally { setBusyId(null); }
  }

  const columns: Column<AuthorizationRule>[] = [
    { header: "Category", render: (r) => <strong>{r.categoryName}</strong> },
    { header: "Authorization required?", render: (r) => (
        <Badge value={r.authorizationRequired ? "ACTIVE" : "DISABLED"} label={r.authorizationRequired ? "REQUIRED" : "NOT REQUIRED"} />
      ) },
    { header: "Actions", render: (r) => (
        <button className="btn" disabled={busyId === r.categoryId} onClick={() => toggle(r)}>
          {busyId === r.categoryId ? "Updating?" : r.authorizationRequired ? "Remove requirement" : "Require authorization"}
        </button>
      ) },
  ];

  return (
    <div>
      <Card title="Authorization Rules">
        <p style={{ color: "var(--color-text-muted)", marginTop: 0 }}>
          Toggle whether a material category requires a verified paper authorization before it can be taken out of the university (FR-3.9.*).
        </p>
        {loading ? <div className="loading"><div className="spinner"></div>Loading...</div>
         : rows.length === 0 ? <EmptyState title="No categories" description="Create a category first." />
         : <Table columns={columns} rows={rows} rowKey={(r) => r.categoryId} />}
      </Card>
    </div>
  );
}
