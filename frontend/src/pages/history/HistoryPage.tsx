import { useEffect, useState } from "react";
import { listTransactions } from "@/api/transactions";
import type { Transaction } from "@/types/api";
import { Card } from "@/components/Card";
import { Button } from "@/components/Button";
import { Input } from "@/components/Input";
import { Table } from "@/components/Table";
import type { Column } from "@/components/Table";
import { Badge } from "@/components/Badge";
import { EmptyState } from "@/components/EmptyState";
import { useToast } from "@/components/Toast";

export function HistoryPage() {
  const [rows, setRows] = useState<Transaction[]>([]);
  const [q, setQ] = useState("");
  const [loading, setLoading] = useState(false);
  const toast = useToast();

  async function load() {
    setLoading(true);
    try {
      const res = await listTransactions(undefined, 0, 100);
      const list = Array.isArray(res) ? res : res.content;
      // client-side filter on q (material / person / entity / performedBy)
      const filtered = q.trim()
        ? list.filter((t) =>
            [t.material, t.person, t.entity, t.performedBy, t.blockReason, t.notes]
              .filter(Boolean)
              .some((s) => String(s).toLowerCase().includes(q.trim().toLowerCase())),
          )
        : list;
      setRows(filtered);
    } catch (e: any) {
      toast.error(e?.message ?? "Failed to load transactions");
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => { load(); /* eslint-disable-next-line */ }, []);

  const columns: Column<Transaction>[] = [
    { header: "Date", render: (t) => new Date(t.transactionTime).toLocaleString() },
    { header: "Material", render: (t) => t.material ?? `#${t.materialId ?? "?"}` },
    { header: "Type", render: (t) => <Badge value={t.type} /> },
    { header: "Status", render: (t) => <Badge value={t.status} /> },
    { header: "Reason", render: (t) => t.blockReason ?? "?" },
    { header: "Person / entity", render: (t) => t.person ?? t.entity ?? "?" },
    { header: "By", render: (t) => t.performedBy },
    { header: "Source", render: (t) => <Badge value={t.source} /> },
  ];

  return (
    <div>
      <Card
        title="Transaction history"
        actions={<Button onClick={load} loading={loading}>Refresh</Button>}
      >
        <form onSubmit={(e) => { e.preventDefault(); load(); }} style={{ display: "flex", gap: 8, marginBottom: 16 }}>
          <Input
            placeholder="Filter by material, person, entity, officer, reason?"
            value={q}
            onChange={(e) => setQ(e.target.value)}
            style={{ flex: 1 }}
          />
          <Button type="submit" loading={loading}>Filter</Button>
        </form>

        {loading ? (
          <div className="loading"><div className="spinner"></div>Loading...</div>
        ) : rows.length === 0 ? (
          <EmptyState title="No transactions found" description="Once gate movements are recorded they will appear here." />
        ) : (
          <Table
            columns={columns}
            rows={rows}
            rowKey={(t) => t.id}
            rowClassName={(t) => (t.status === "BLOCKED" ? "row-blocked" : "")}
          />
        )}
      </Card>
    </div>
  );
}

