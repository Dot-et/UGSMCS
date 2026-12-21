import { useEffect, useState } from "react";
import { listEntities, createEntity } from "@/api/entities";
import type { ResponsibleEntity } from "@/types/api";
import { Card } from "@/components/Card";
import { Button } from "@/components/Button";
import { Input } from "@/components/Input";
import { Field } from "@/components/Field";
import { Table } from "@/components/Table";
import type { Column } from "@/components/Table";
import { Badge } from "@/components/Badge";
import { Modal } from "@/components/Modal";
import { EmptyState } from "@/components/EmptyState";
import { useToast } from "@/components/Toast";

export function EntitiesAdminPage() {
  const [rows, setRows] = useState<ResponsibleEntity[]>([]);
  const [loading, setLoading] = useState(false);
  const [createOpen, setCreateOpen] = useState(false);
  const [name, setName] = useState("");
  const [description, setDescription] = useState("");
  const [busy, setBusy] = useState(false);
  const toast = useToast();

  async function load() {
    setLoading(true);
    try { setRows(await listEntities()); }
    catch (e: any) { toast.error(e?.message ?? "Failed to load entities"); }
    finally { setLoading(false); }
  }
  useEffect(() => { load(); /* eslint-disable-next-line */ }, []);

  async function submit() {
    setBusy(true);
    try {
      await createEntity({ name: name.trim(), description: description.trim() || null });
      toast.success("Entity created");
      setCreateOpen(false); setName(""); setDescription("");
      await load();
    } catch (e: any) { toast.error(e?.message ?? "Create failed"); }
    finally { setBusy(false); }
  }

  const columns: Column<ResponsibleEntity>[] = [
    { header: "Name", render: (e) => <strong>{e.name}</strong> },
    { header: "Description", render: (e) => e.description ?? "?" },
    { header: "Status", render: (e) => <Badge value={e.active ? "ACTIVE" : "DISABLED"} /> },
  ];

  return (
    <div>
      <Card title="Responsible Entities"
        actions={<Button variant="primary" onClick={() => setCreateOpen(true)}>New entity</Button>}>
        {loading ? <div className="loading"><div className="spinner"></div>Loading...</div>
         : rows.length === 0 ? <EmptyState title="No entities" description="Add departments or other entities that own university material." />
         : <Table columns={columns} rows={rows} rowKey={(e) => e.id} />}
      </Card>

      <Modal open={createOpen} onClose={() => setCreateOpen(false)} title="New responsible entity"
        footer={<>
          <Button onClick={() => setCreateOpen(false)}>Cancel</Button>
          <Button variant="primary" disabled={!name.trim() || busy} loading={busy} onClick={submit}>Create</Button>
        </>}>
        <Field label="Name" required><Input value={name} onChange={(e) => setName(e.target.value)} autoFocus /></Field>
        <Field label="Description"><Input value={description} onChange={(e) => setDescription(e.target.value)} /></Field>
      </Modal>
    </div>
  );
}
