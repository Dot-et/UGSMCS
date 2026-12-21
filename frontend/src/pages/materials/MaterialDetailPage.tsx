import { useEffect, useState } from "react";
import { useParams, Link } from "react-router-dom";
import { getMaterial, approveMaterial, rejectMaterial, deactivateMaterial } from "@/api/materials";
import { listTransactions } from "@/api/transactions";
import type { Material, Transaction } from "@/types/api";
import { Card } from "@/components/Card";
import { Button } from "@/components/Button";
import { Badge } from "@/components/Badge";
import { ConfirmDialog } from "@/components/ConfirmDialog";
import { Table } from "@/components/Table";
import type { Column } from "@/components/Table";
import { useToast } from "@/components/Toast";
import { useAuth } from "@/auth/AuthContext";

export function MaterialDetailPage() {
  const { id } = useParams<{ id: string }>();
  const toast = useToast();
  const { user } = useAuth();
  const [material, setMaterial] = useState<Material | null>(null);
  const [transactions, setTransactions] = useState<Transaction[]>([]);
  const [loading, setLoading] = useState(true);
  const [confirmReject, setConfirmReject] = useState(false);
  const [confirmDeactivate, setConfirmDeactivate] = useState(false);

  async function load() {
    if (!id) return;
    setLoading(true);
    try {
      const m = await getMaterial(Number(id));
      setMaterial(m);
      const tx = await listTransactions(Number(id), 0, 50);
      setTransactions(Array.isArray(tx) ? tx : tx.content);
    } catch (e: any) {
      toast.error(e?.message ?? "Failed to load material");
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => { load(); /* eslint-disable-next-line */ }, [id]);

  if (loading) return <div className="loading"><div className="spinner"></div>Loading...</div>;
  if (!material) return <div className="error-banner">Material not found</div>;

  const isAdmin = user?.role === "ADMINISTRATOR";
  const txColumns: Column<Transaction>[] = [
    { header: "Date", render: (t) => new Date(t.transactionTime).toLocaleString() },
    { header: "Type", render: (t) => <Badge value={t.type} /> },
    { header: "Status", render: (t) => <Badge value={t.status} /> },
    { header: "By", render: (t) => t.performedBy },
    { header: "Block reason", render: (t) => t.blockReason ?? "?" },
  ];

  async function doApprove() {
    try { setMaterial(await approveMaterial(material!.id)); toast.success("Approved"); }
    catch (e: any) { toast.error(e?.message ?? "Approve failed"); }
  }
  async function doReject() {
    try { setMaterial(await rejectMaterial(material!.id)); toast.success("Rejected"); setConfirmReject(false); }
    catch (e: any) { toast.error(e?.message ?? "Reject failed"); }
  }
  async function doDeactivate() {
    try { setMaterial(await deactivateMaterial(material!.id)); toast.success("Deactivated"); setConfirmDeactivate(false); }
    catch (e: any) { toast.error(e?.message ?? "Deactivate failed"); }
  }

  return (
    <div>
      <Card title={`${material.brand} ${material.model}`} actions={<Link to="/materials" className="btn btn-ghost">? Back</Link>}>
        <div style={{ display: "grid", gridTemplateColumns: "repeat(auto-fit, minmax(220px, 1fr))", gap: 16 }}>
          <div><div className="form-label">Type</div><Badge value={material.equipmentType} /></div>
          <div><div className="form-label">Category</div>{material.categoryName}</div>
          <div><div className="form-label">Serial</div>{material.serialNumber ?? "?"}</div>
          <div><div className="form-label">Asset tag</div>{material.assetTag ?? "?"}</div>
          <div><div className="form-label">Owner</div>{material.personName ?? material.entityName ?? "?"}</div>
          <div><div className="form-label">Ownership type</div>{material.ownershipType.replace("_", " ")}</div>
          <div><div className="form-label">Current status</div><Badge value={material.currentStatus} /></div>
          <div><div className="form-label">Lifecycle</div><Badge value={material.lifecycleStatus} /></div>
          <div><div className="form-label">Approval</div><Badge value={material.approvalStatus} /></div>
          <div><div className="form-label">Available</div>{material.availableQuantity}</div>
        </div>

        {isAdmin && material.approvalStatus === "PENDING" && (
          <div style={{ marginTop: 20, display: "flex", gap: 8 }}>
            <Button variant="primary" onClick={doApprove}>Approve</Button>
            <Button variant="danger" onClick={() => setConfirmReject(true)}>Reject</Button>
          </div>
        )}
        {isAdmin && material.active && (
          <div style={{ marginTop: 12 }}>
            <Button variant="danger" onClick={() => setConfirmDeactivate(true)}>Deactivate</Button>
          </div>
        )}
      </Card>

      <Card title="Transaction history">
        {transactions.length === 0 ? <p style={{ color: "#64748b" }}>No transactions for this material yet.</p>
          : <Table columns={txColumns} rows={transactions} rowKey={(t) => t.id}
              rowClassName={(t) => t.status === "BLOCKED" ? "row-blocked" : ""} />}
      </Card>

      <ConfirmDialog open={confirmReject} onClose={() => setConfirmReject(false)} onConfirm={doReject}
                     title="Reject material" message="The material record will be marked REJECTED and cannot be used." confirmLabel="Reject" danger />
      <ConfirmDialog open={confirmDeactivate} onClose={() => setConfirmDeactivate(false)} onConfirm={doDeactivate}
                     title="Deactivate material" message="The material record will be deactivated and blocked from movement." confirmLabel="Deactivate" danger />
    </div>
  );
}

