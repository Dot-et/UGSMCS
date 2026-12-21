import { useEffect, useState } from "react";
import { listCategories, createCategory, updateCategory } from "@/api/categories";
import type { Category } from "@/types/api";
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

export function CategoriesAdminPage() {
  const [rows, setRows] = useState<Category[]>([]);
  const [loading, setLoading] = useState(false);
  const [editing, setEditing] = useState<Category | null>(null);
  const [createOpen, setCreateOpen] = useState(false);
  const [name, setName] = useState("");
  const [description, setDescription] = useState("");
  const [active, setActive] = useState(true);
  const [busy, setBusy] = useState(false);
  const toast = useToast();

  async function load() {
    setLoading(true);
    try { setRows(await listCategories()); }
    catch (e: any) { toast.error(e?.message ?? "Failed to load categories"); }
    finally { setLoading(false); }
  }
  useEffect(() => { load(); /* eslint-disable-next-line */ }, []);

  function openCreate() {
    setEditing(null);
    setName(""); setDescription(""); setActive(true);
    setCreateOpen(true);
  }

  function openEdit(c: Category) {
    setEditing(c);
    setName(c.name); setDescription(c.description ?? ""); setActive(c.active);
    setCreateOpen(true);
  }

  async function submit() {
    setBusy(true);
    try {
      const payload = { name: name.trim(), description: description.trim() || null, active };
      if (editing) await updateCategory(editing.id, payload);
      else await createCategory(payload);
      toast.success(editing ? "Updated" : "Created");
      setCreateOpen(false);
      await load();
    } catch (e: any) { toast.error(e?.message ?? "Save failed"); }
    finally { setBusy(false); }
  }

  const columns: Column<Category>[] = [
    { header: "Name", render: (c) => <strong>{c.name}</strong> },
    { header: "Description", render: (c) => c.description ?? "?" },
    { header: "Status", render: (c) => <Badge value={c.active ? "ACTIVE" : "DISABLED"} /> },
    { header: "Actions", render: (c) => (
      <div style={{ display: "flex", gap: 6 }}>
        <Button size="sm" onClick={() => openEdit(c)}>Edit</Button>
      </div>
    ) },
  ];

  return (
    <div>
      <Card
        title="Material Categories"
        actions={<Button variant="primary" onClick={openCreate}>New category</Button>}
      >
        {loading ? <div className="loading"><div className="spinner"></div>Loading...</div>
         : rows.length === 0 ? <EmptyState title="No categories" description="Create a category to classify materials." />
         : <Table columns={columns} rows={rows} rowKey={(c) => c.id} />}
      </Card>

      <Modal
        open={createOpen}
        onClose={() => setCreateOpen(false)}
        title={editing ? "Edit category" : "New category"}
        footer={<>
          <Button onClick={() => setCreateOpen(false)}>Cancel</Button>
          <Button variant="primary" disabled={!name.trim() || busy} loading={busy} onClick={submit}>{editing ? "Save" : "Create"}</Button>
        </>}
      >
        <Field label="Name" required><Input value={name} onChange={(e) => setName(e.target.value)} autoFocus /></Field>
        <Field label="Description"><Input value={description} onChange={(e) => setDescription(e.target.value)} /></Field>
        <label className="checkbox-label">
          <input type="checkbox" checked={active} onChange={(e) => setActive(e.target.checked)} />
          <span>Active</span>
        </label>
      </Modal>
    </div>
  );
}
