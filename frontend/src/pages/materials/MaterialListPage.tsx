import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { searchMaterials } from "@/api/materials";
import type { ApprovalStatus, Material } from "@/types/api";
import { Card } from "@/components/Card";
import { Button } from "@/components/Button";
import { Input } from "@/components/Input";
import { Table } from "@/components/Table";
import type { Column } from "@/components/Table";
import { Badge } from "@/components/Badge";
import { EmptyState } from "@/components/EmptyState";
import { useToast } from "@/components/Toast";

export function MaterialListPage() {
  const [rows, setRows] = useState<Material[]>([]);
  const [q, setQ] = useState("");
  const [approval, setApproval] = useState<ApprovalStatus | "">("");
  const [loading, setLoading] = useState(false);
  const toast = useToast();

  async function load() {
    setLoading(true);
    try {
      const data = await searchMaterials(q.trim() || undefined, approval || undefined);
      setRows(data);
    } catch (e: any) {
      toast.error(e?.message ?? "Failed to load materials");
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => { load(); /* eslint-disable-next-line */ }, []);

  const columns: Column<Material>[] = [
    { header: "Brand / model", render: (m) => <Link to={`/materials/${m.id}`}><strong>{m.brand} {m.model}</strong></Link> },
    { header: "Identifier", render: (m) => m.serialNumber ?? m.assetTag ?? m.alternativeDescription ?? "?" },
    { header: "Category", render: (m) => m.categoryName },
    { header: "Owner", render: (m) => m.personName ?? m.entityName ?? "?" },
    { header: "Status", render: (m) => (
      <span style={{ display: "flex", gap: 4, flexWrap: "wrap" }}>
        <Badge value={m.currentStatus} />
        <Badge value={m.approvalStatus} />
        {m.lifecycleStatus !== "ACTIVE" && <Badge value={m.lifecycleStatus} />}
      </span>
    ) },
  ];

  return (
    <div>
      <Card title="Materials" actions={<Link to="/materials/new" className="btn btn-primary">Register material</Link>}>
        <form onSubmit={(e) => { e.preventDefault(); load(); }} style={{ display: "flex", gap: 8, marginBottom: 16, flexWrap: "wrap" }}>
          <Input placeholder="Search by brand, model, serial, asset tag" value={q} onChange={(e) => setQ(e.target.value)} style={{ flex: 1, minWidth: 200 }} />
          <select value={approval} onChange={(e) => setApproval(e.target.value as ApprovalStatus | "")} style={{ width: 200 }}>
            <option value="">All approvals</option>
            <option value="PENDING">Pending</option>
            <option value="APPROVED">Approved</option>
            <option value="REJECTED">Rejected</option>
          </select>
          <Button type="submit" loading={loading}>Search</Button>
        </form>
        {loading ? <div className="loading"><div className="spinner"></div>Loading...</div>
         : rows.length === 0 ? <EmptyState title="No materials found" description="Try a different search, or register a new material."
             action={<Link to="/materials/new" className="btn btn-primary">Register material</Link>} />
         : <Table columns={columns} rows={rows} rowKey={(m) => m.id} />}
      </Card>
    </div>
  );
}

