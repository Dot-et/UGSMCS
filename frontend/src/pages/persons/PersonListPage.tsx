import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { searchPersons } from "@/api/persons";
import type { Person } from "@/types/api";
import { Card } from "@/components/Card";
import { Button } from "@/components/Button";
import { Input } from "@/components/Input";
import { Table } from "@/components/Table";
import type { Column } from "@/components/Table";
import { Badge } from "@/components/Badge";
import { EmptyState } from "@/components/EmptyState";
import { useToast } from "@/components/Toast";

export function PersonListPage() {
  const [rows, setRows] = useState<Person[]>([]);
  const [q, setQ] = useState("");
  const [loading, setLoading] = useState(false);
  const toast = useToast();

  async function load() {
    setLoading(true);
    try {
      const data = await searchPersons(q.trim() || undefined);
      setRows(data);
    } catch (e: any) {
      toast.error(e?.message ?? "Failed to load persons");
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => { load(); /* eslint-disable-next-line */ }, []);

  const columns: Column<Person>[] = [
    { header: "Name", render: (p) => <Link to={`/persons/${p.id}`}><strong>{p.fullName}</strong></Link> },
    { header: "Type", render: (p) => <Badge value={p.personType} /> },
    { header: "ID", render: (p) => p.identificationNumber ?? p.guestId ?? "?" },
    { header: "Phone", render: (p) => p.phone ?? "?" },
    { header: "Active", render: (p) => <Badge value={p.active ? "ACTIVE" : "DISABLED"} /> },
  ];

  return (
    <div>
      <Card
        title="Persons"
        actions={
          <Link to="/persons/new" className="btn btn-primary">Register person</Link>
        }
      >
        <form onSubmit={(e) => { e.preventDefault(); load(); }} style={{ display: "flex", gap: 8, marginBottom: 16 }}>
          <Input placeholder="Search by name, ID or guest ID" value={q} onChange={(e) => setQ(e.target.value)} />
          <Button type="submit" loading={loading}>Search</Button>
        </form>
        {loading ? (
          <div className="loading"><div className="spinner"></div>Loading...</div>
        ) : rows.length === 0 ? (
          <EmptyState
            title="No persons found"
            description="Try a different search, or register a new person."
            action={<Link to="/persons/new" className="btn btn-primary">Register person</Link>}
          />
        ) : (
          <Table columns={columns} rows={rows} rowKey={(p) => p.id} />
        )}
      </Card>
    </div>
  );
}

