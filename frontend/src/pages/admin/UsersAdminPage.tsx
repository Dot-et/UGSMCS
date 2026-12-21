import { useEffect, useState } from "react";
import { listUsers, createUser, setUserStatus, resetUserPassword } from "@/api/users";
import type { User, AccountStatus } from "@/types/api";
import { Card } from "@/components/Card";
import { Button } from "@/components/Button";
import { Input } from "@/components/Input";
import { Field } from "@/components/Field";
import { Table } from "@/components/Table";
import type { Column } from "@/components/Table";
import { Badge } from "@/components/Badge";
import { Modal } from "@/components/Modal";
import { ConfirmDialog } from "@/components/ConfirmDialog";
import { EmptyState } from "@/components/EmptyState";
import { useToast } from "@/components/Toast";

export function UsersAdminPage() {
  const [rows, setRows] = useState<User[]>([]);
  const [loading, setLoading] = useState(false);
  const [createOpen, setCreateOpen] = useState(false);
  const [username, setUsername] = useState("");
  const [fullName, setFullName] = useState("");
  const [password, setPassword] = useState("");
  const [busy, setBusy] = useState(false);
  const [confirmDisable, setConfirmDisable] = useState<User | null>(null);
  const [confirmEnable, setConfirmEnable] = useState<User | null>(null);
  const [resetFor, setResetFor] = useState<User | null>(null);
  const [newPw, setNewPw] = useState("");
  const toast = useToast();

  async function load() {
    setLoading(true);
    try { setRows(await listUsers()); }
    catch (e: any) { toast.error(e?.message ?? "Failed to load users"); }
    finally { setLoading(false); }
  }

  useEffect(() => { load(); /* eslint-disable-next-line */ }, []);

  async function onCreate() {
    setBusy(true);
    try {
      await createUser({ username: username.trim(), fullName: fullName.trim(), password });
      toast.success("Officer created");
      setCreateOpen(false);
      setUsername(""); setFullName(""); setPassword("");
      await load();
    } catch (e: any) { toast.error(e?.message ?? "Create failed"); }
    finally { setBusy(false); }
  }

  async function toggleStatus(user: User, next: AccountStatus) {
    try {
      await setUserStatus(user.id, { status: next });
      toast.success(`Account ${next === "ACTIVE" ? "enabled" : "disabled"}`);
      await load();
    } catch (e: any) { toast.error(e?.message ?? "Status change failed"); }
  }

  async function doReset() {
    if (!resetFor) return;
    if (newPw.length < 8) { toast.error("Password must be at least 8 characters"); return; }
    try {
      await resetUserPassword(resetFor.id, { newPassword: newPw });
      toast.success("Password reset ? user must change at next login");
      setResetFor(null); setNewPw("");
    } catch (e: any) { toast.error(e?.message ?? "Reset failed"); }
  }

  const columns: Column<User>[] = [
    { header: "Username", render: (u) => <strong>{u.username}</strong> },
    { header: "Full name", render: (u) => u.fullName },
    { header: "Role", render: (u) => <Badge value={u.role} /> },
    { header: "Status", render: (u) => <Badge value={u.accountStatus} /> },
    { header: "Must change pw", render: (u) => (u.mustChangePassword ? "Yes" : "No") },
    { header: "Actions", render: (u) => (
        <div style={{ display: "flex", gap: 6, flexWrap: "wrap" }}>
          {u.role !== "ADMINISTRATOR" && (
            <>
              {u.accountStatus === "ACTIVE" ? (
                <Button size="sm" variant="danger" onClick={() => setConfirmDisable(u)}>Disable</Button>
              ) : (
                <Button size="sm" onClick={() => setConfirmEnable(u)}>Enable</Button>
              )}
              <Button size="sm" onClick={() => { setResetFor(u); setNewPw(""); }}>Reset password</Button>
            </>
          )}
        </div>
      ) },
  ];

  return (
    <div>
      <Card
        title="Security Officers"
        actions={<Button variant="primary" onClick={() => setCreateOpen(true)}>New officer</Button>}
      >
        {loading ? <div className="loading"><div className="spinner"></div>Loading...</div>
         : rows.length === 0 ? <EmptyState title="No users" description="Create the first Security Officer." />
         : <Table columns={columns} rows={rows} rowKey={(u) => u.id} />}
      </Card>

      <Modal
        open={createOpen}
        onClose={() => setCreateOpen(false)}
        title="Create Security Officer"
        footer={<>
          <Button onClick={() => setCreateOpen(false)}>Cancel</Button>
          <Button variant="primary" disabled={!username.trim() || !fullName.trim() || password.length < 8 || busy} loading={busy} onClick={onCreate}>Create</Button>
        </>}
      >
        <Field label="Username" required><Input value={username} onChange={(e) => setUsername(e.target.value)} autoFocus /></Field>
        <Field label="Full name" required><Input value={fullName} onChange={(e) => setFullName(e.target.value)} /></Field>
        <Field label="Initial password" required hint="Minimum 8 characters">
          <Input type="password" value={password} onChange={(e) => setPassword(e.target.value)} />
        </Field>
      </Modal>

      <ConfirmDialog open={!!confirmDisable} onClose={() => setConfirmDisable(null)} onConfirm={() => { toggleStatus(confirmDisable!, "DISABLED"); setConfirmDisable(null); }}
        title="Disable account" message={`Disable ${confirmDisable?.username}? They will no longer be able to log in.`} confirmLabel="Disable" danger />

      <ConfirmDialog open={!!confirmEnable} onClose={() => setConfirmEnable(null)} onConfirm={() => { toggleStatus(confirmEnable!, "ACTIVE"); setConfirmEnable(null); }}
        title="Enable account" message={`Re-enable ${confirmEnable?.username}?`} confirmLabel="Enable" />

      <Modal open={!!resetFor} onClose={() => { setResetFor(null); setNewPw(""); }}
        title={`Reset password ? ${resetFor?.username}`}
        footer={<>
          <Button onClick={() => { setResetFor(null); setNewPw(""); }}>Cancel</Button>
          <Button variant="primary" disabled={newPw.length < 8} onClick={doReset}>Reset password</Button>
        </>}
      >
        <Field label="New password" required hint="Minimum 8 characters. The user must change it at next login.">
          <Input type="password" value={newPw} onChange={(e) => setNewPw(e.target.value)} autoFocus />
        </Field>
      </Modal>
    </div>
  );
}
