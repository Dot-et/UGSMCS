import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { searchMaterials, approveMaterial, rejectMaterial } from "@/api/materials";
import type { Material } from "@/types/api";
import { Card } from "@/components/Card";
import { Button } from "@/components/Button";
import { Table } from "@/components/Table";
import type { Column } from "@/components/Table";
import { Badge } from "@/components/Badge";
import { ConfirmDialog } from "@/components/ConfirmDialog";
import { EmptyState } from "@/components/EmptyState";
import { useToast } from "@/components/Toast";

export function PendingMaterialsPage() {
  const [rows, setRows] = useState<Material[]>([]);
  const [loading, setLoading] = useState(false);
  const [confirmReject, setConfirmReject] = useState<Material | null>(null);
  const toast = useToast();

  async function load() {
    setLoading(true);
    try { setRows(await searchMaterials(undefined, "PENDING")); }
    catch (e: any) { toast.error(e?.message ?? "Failed to load pending materials"); }
    finally { setLoading(false); }
  }
  useEffect(() => { load(); /* eslint-disable-next-line */ }, []);

  async function doApprove(m: Material) {
    try {
      await approveMaterial(m.id);
      toast.success(`Approved ${m.brand} ${m.model}`);
      await load();
    } catch (e: any) { toast.error(e?.message ?? "Approve failed"); }
  }
  async function doReject(m: Material) {
    try {
      await rejectMaterial(m.id);
      toast.success(`Rejected ${m.brand} ${m.model}`);
      setConfirmReject(null);
      await load();
    } catch (e: any) { toast.error(e?.message ?? "Reject failed"); }
  }

  const columns: Column<Material>[] = [
    { header: "Material", render: (m) => <Link to={`/materials/${m.id}`}><strong>{m.brand} {m.model}</strong></Link> },
    { header: "Serial / asset", render: (m) => m.serialNumber ?? m.assetTag ?? m.alternativeDescription ?? "?" },
    { header: "Owner", render: (m) => m.personName ?? m.entityName ?? "?" },
    { header: "Ownership", render: (m) => m.ownershipType.replace("_", " ") },
    { header: "Status", render: (m) => <Badge value={m.approvalStatus} /> },
    { header: "Actions", render: (m) => (
        <div style={{ display: "flex", gap: 6 }}>
          <Button size="sm" variant="primary" onClick={() => doApprove(m)}>Approve</Button>
          <Button size="sm" variant="danger" onClick={() => setConfirmReject(m)}>Reject</Button>
        </div>
      ) },
  ];

  return (
    <div>
      <Card title="Pending Material Approvals">
        <p style={{ color: "var(--color-text-muted)", marginTop: 0 }}>
          University-owned records and records without a serial/asset tag require an Administrator approval before they can be used at the gate (FR-3.4.23).
        </p>
        {loading ? <div className="loading"><div className="spinner"></div>Loading...</div>
         : rows.length === 0 ? <EmptyState title="Nothing pending" description="No material records are waiting for approval." />
         : <Table columns={columns} rows={rows} rowKey={(m) => m.id} />}
      </Card>

      <ConfirmDialog open={!!confirmReject} onClose={() => setConfirmReject(null)} onConfirm={() => doReject(confirmReject!)}
        title="Reject material"
        message={`Reject ${confirmReject?.brand} ${confirmReject?.model}? The record will be marked REJECTED.`}
        confirmLabel="Reject" danger />
    </div>
  );
}
