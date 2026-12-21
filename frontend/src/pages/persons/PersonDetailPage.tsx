import { useEffect, useState } from "react";
import { useParams, useNavigate, Link } from "react-router-dom";
import { getPerson, updatePerson, deactivatePerson } from "@/api/persons";
import { listByPerson } from "@/api/transactions";
import type { Person, Transaction } from "@/types/api";
import { Card } from "@/components/Card";
import { Button } from "@/components/Button";
import { Input } from "@/components/Input";
import { Field } from "@/components/Field";
import { Badge } from "@/components/Badge";
import { Table } from "@/components/Table";
import type { Column } from "@/components/Table";
import { ConfirmDialog } from "@/components/ConfirmDialog";
import { useToast } from "@/components/Toast";
import { useAuth } from "@/auth/AuthContext";

export function PersonDetailPage() {
  const { id } = useParams<{ id: string }>();
  const navigate = useNavigate();
  const toast = useToast();
  const { user } = useAuth();
  const [person, setPerson] = useState<Person | null>(null);
  const [history, setHistory] = useState<Transaction[]>([]);
  const [loading, setLoading] = useState(true);
  const [editing, setEditing] = useState(false);
  const [fullName, setFullName] = useState("");
  const [phone, setPhone] = useState("");
  const [confirmDeactivate, setConfirmDeactivate] = useState(false);

  useEffect(() => {
    if (!id) return;
    setLoading(true);
    getPerson(Number(id))
      .then((p) => {
        setPerson(p);
        setFullName(p.fullName);
        setPhone(p.phone ?? "");
        return listByPerson(p.id, 0, 20);
      })
      .then((h) => { if (h) setHistory(h); })
      .catch((e) => toast.error(e?.message ?? "Failed to load person"))
      .finally(() => setLoading(false));
  }, [id, toast]);

  if (loading) return <div className="loading"><div className="spinner"></div>Loading...</div>;
  if (!person) return <div className="error-banner">Person not found</div>;

  async function saveEdit() {
    try {
      const updated = await updatePerson(person!.id, { fullName: fullName.trim(), phone: phone.trim() || null });
      setPerson(updated);
      setEditing(false);
      toast.success("Saved");
    } catch (e: any) {
      toast.error(e?.message ?? "Save failed");
    }
  }

  async function confirmDeactivateAction() {
    try {
      const updated = await deactivatePerson(person!.id);
      setPerson(updated);
      toast.success("Person deactivated");
    } catch (e: any) {
      toast.error(e?.message ?? "Deactivate failed");
    }
    setConfirmDeactivate(false);
  }

  const isAdmin = user?.role === "ADMINISTRATOR";

  const txColumns: Column<Transaction>[] = [
    { header: "Date", render: (t) => new Date(t.transactionTime).toLocaleString() },
    { header: "Material", render: (t) => t.material ?? `#${t.materialId ?? "?"}` },
    { header: "Type", render: (t) => <Badge value={t.type} /> },
    { header: "Status", render: (t) => <Badge value={t.status} /> },
    { header: "Reason", render: (t) => t.blockReason ?? "?" },
    { header: "By", render: (t) => t.performedBy },
  ];

  return (
    <div>
      <Card title={person.fullName} actions={<Link to="/persons" className="btn btn-ghost">? Back</Link>}>
        <div style={{ display: "grid", gridTemplateColumns: "repeat(auto-fit, minmax(240px, 1fr))", gap: 16 }}>
          <div><div className="form-label">Type</div><Badge value={person.personType} /></div>
          <div><div className="form-label">Identification</div>{person.identificationNumber ?? person.guestId ?? "?"}</div>
          <div><div className="form-label">Phone</div>{person.phone ?? "?"}</div>
          <div><div className="form-label">Status</div><Badge value={person.active ? "ACTIVE" : "DISABLED"} /></div>
        </div>

        {editing ? (
          <div style={{ marginTop: 20, maxWidth: 500 }}>
            <Field label="Full name" required><Input value={fullName} onChange={(e) => setFullName(e.target.value)} /></Field>
            <Field label="Phone"><Input value={phone} onChange={(e) => setPhone(e.target.value)} /></Field>
            <div style={{ display: "flex", gap: 8 }}>
              <Button onClick={() => { setEditing(false); setFullName(person.fullName); setPhone(person.phone ?? ""); }}>Cancel</Button>
              <Button variant="primary" onClick={saveEdit}>Save</Button>
            </div>
          </div>
        ) : (
          <div style={{ marginTop: 20, display: "flex", gap: 8 }}>
            <Button onClick={() => setEditing(true)}>Edit name & phone</Button>
            {isAdmin && person.active && (
              <Button variant="danger" onClick={() => setConfirmDeactivate(true)}>Deactivate</Button>
            )}
          </div>
        )}
      </Card>

      <Card title="Gate movements">
        {history.length === 0 ? (
          <p style={{ color: "var(--color-text-muted)" }}>No gate movements for this person yet.</p>
        ) : (
          <Table
            columns={txColumns}
            rows={history}
            rowKey={(t) => t.id}
            rowClassName={(t) => (t.status === "BLOCKED" ? "row-blocked" : "")}
          />
        )}
      </Card>

      <ConfirmDialog
        open={confirmDeactivate}
        onClose={() => setConfirmDeactivate(false)}
        onConfirm={confirmDeactivateAction}
        title="Deactivate person"
        message="This person will remain in the system but will no longer be usable for gate transactions."
        confirmLabel="Deactivate"
        danger
      />
    </div>
  );
}
