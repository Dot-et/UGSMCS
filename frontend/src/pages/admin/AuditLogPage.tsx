import { useEffect, useState } from "react";
import { listAuditLogs } from "@/api/audit";
import type { AuditLogEntry } from "@/types/api";
import { Card } from "@/components/Card";
import { Button } from "@/components/Button";
import { Table } from "@/components/Table";
import type { Column } from "@/components/Table";
import { Badge } from "@/components/Badge";
import { Pagination } from "@/components/Pagination";
import { EmptyState } from "@/components/EmptyState";
import { useToast } from "@/components/Toast";

export function AuditLogPage() {
  const [rows, setRows] = useState<AuditLogEntry[]>([]);
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [totalElements, setTotalElements] = useState(0);
  const [loading, setLoading] = useState(false);
  const toast = useToast();

  async function load(p = 0) {
    setLoading(true);
    try {
      const res = await listAuditLogs(p, 50);
      setRows(res.content);
      setPage(res.number);
      setTotalPages(res.totalPages);
      setTotalElements(res.totalElements);
    } catch (e: any) { toast.error(e?.message ?? "Failed to load audit log"); }
    finally { setLoading(false); }
  }
  useEffect(() => { load(0); /* eslint-disable-next-line */ }, []);

  const columns: Column<AuditLogEntry>[] = [
    { header: "When", render: (a) => new Date(a.actionDate).toLocaleString() },
    { header: "User", render: (a) => <strong>{a.username}</strong> },
    { header: "Action", render: (a) => <Badge value="INFO" label={a.actionType} /> },
    { header: "Record", render: (a) => `${a.affectedRecord} #${a.recordId ?? "?"}` },
    { header: "Change", render: (a) => (a.oldValue || a.newValue) ? `${a.oldValue ?? "?"} ? ${a.newValue ?? "?"}` : "?" },
    { header: "Notes", render: (a) => a.description ?? "?" },
  ];

  return (
    <div>
      <Card title="Audit Log" actions={<Button onClick={() => load(page)} loading={loading}>Refresh</Button>}>
        {loading ? <div className="loading"><div className="spinner"></div>Loading...</div>
         : rows.length === 0 ? <EmptyState title="No audit entries" description="Important changes are recorded here." />
         : <>
            <Table columns={columns} rows={rows} rowKey={(a) => a.id} />
            <Pagination page={page} totalPages={totalPages} onPageChange={load} totalElements={totalElements} />
           </>}
      </Card>
    </div>
  );
}
