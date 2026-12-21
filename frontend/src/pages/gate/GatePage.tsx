import { useState } from "react";
import { recordEntry, recordExit } from "@/api/gate";
import { searchPersons, personPhotoUrl } from "@/api/persons";
import { listByPerson as listMaterialsByPerson } from "@/api/materials";
import { listByPerson as listHistoryByPerson } from "@/api/transactions";
import type { Person, Material, Transaction, GateRequest, GateResult } from "@/types/api";
import { ApiError, isAuthorizationRequired } from "@/api/errors";
import { Card } from "@/components/Card";
import { Button } from "@/components/Button";
import { Input } from "@/components/Input";
import { Field } from "@/components/Field";
import { Badge } from "@/components/Badge";
import { Spinner } from "@/components/Spinner";
import { useToast } from "@/components/Toast";
import { t } from "@/i18n";

type Mode = "choose" | "entry" | "exit";

export function GatePage() {
  const [mode, setMode] = useState<Mode>("choose");
  if (mode === "choose") {
    return (
      <div>
        <Card title="Gate operations">
          <p style={{ color: "var(--color-text-muted)", marginBottom: 24 }}>
            Choose the movement. You will identify the person first; the system shows their materials.
          </p>
          <div style={{ display: "flex", gap: 16, flexWrap: "wrap" }}>
            <Button variant="primary" size="lg" onClick={() => setMode("entry")}>Record entry</Button>
            <Button variant="primary" size="lg" onClick={() => setMode("exit")}>Record exit</Button>
          </div>
        </Card>
      </div>
    );
  }
  return <GateFlow type={mode === "entry" ? "ENTRY" : "EXIT"} onDone={() => setMode("choose")} />;
}

function GateFlow({ type, onDone }: { type: "ENTRY" | "EXIT"; onDone: () => void }) {
  const toast = useToast();
  const [step, setStep] = useState<1 | 2 | 3 | 4 | 5>(1);
  const [person, setPerson] = useState<Person | null>(null);
  const [materials, setMaterials] = useState<Material[]>([]);
  const [history, setHistory] = useState<Transaction[]>([]);
  const [material, setMaterial] = useState<Material | null>(null);
  const [identityVerified, setIdentityVerified] = useState(false);
  const [identifierConfirmed, setIdentifierConfirmed] = useState(false);
  const [authorizationVerified, setAuthorizationVerified] = useState(false);
  const [authorizationDocumentNumber, setAuthorizationDocumentNumber] = useState("");
  const [notes, setNotes] = useState("");
  const [busy, setBusy] = useState(false);
  const [result, setResult] = useState<GateResult | null>(null);
  const [needsAuthorization, setNeedsAuthorization] = useState(false);
  const [authError, setAuthError] = useState<string | null>(null);

  function resetFlow() {
    setStep(1); setPerson(null); setMaterials([]); setHistory([]); setMaterial(null);
    setIdentityVerified(false); setIdentifierConfirmed(false);
    setAuthorizationVerified(false); setAuthorizationDocumentNumber("");
    setNotes(""); setResult(null); setNeedsAuthorization(false); setAuthError(null);
  }

  async function submit() {
    if (!material || !person) return;
    const request: GateRequest = {
      materialId: material.id, personId: person.id, entityId: null, carrierPersonId: null,
      identityVerified, identifierConfirmed,
      authorizationVerified: needsAuthorization ? authorizationVerified : null,
      authorizationDocumentNumber: needsAuthorization ? authorizationDocumentNumber.trim() || null : null,
      notes: notes.trim() || null,
    };
    setBusy(true); setAuthError(null);
    try {
      const r = type === "ENTRY" ? await recordEntry(request) : await recordExit(request);
      setResult(r); setStep(5);
    } catch (e) {
      if (e instanceof ApiError) {
        if (isAuthorizationRequired(e)) {
          setNeedsAuthorization(true);
          setAuthError("This exit requires a verified paper authorization. Inspect the paper document, tick the box and enter the document number, then resubmit.");
          setStep(4);
        } else if (e.status === 409 && e.body) {
          setResult(e.body as unknown as GateResult); setStep(5);
        } else {
          toast.error(e.message);
        }
      } else {
        toast.error("Request failed");
      }
    } finally { setBusy(false); }
  }

  return (
    <div>
      <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", marginBottom: 16 }}>
        <h2 style={{ margin: 0 }}>{type === "ENTRY" ? "Record entry" : "Record exit"}</h2>
        <a href="#" onClick={(e) => { e.preventDefault(); onDone(); }} className="btn btn-ghost">? Back</a>
      </div>

      {step === 1 && (
        <PersonFirstStep onIdentified={async (p) => {
          setPerson(p); setIdentityVerified(false);
          try {
            const [mats, hist] = await Promise.all([
              listMaterialsByPerson(p.id).catch(() => []),
              listHistoryByPerson(p.id, 0, 5).catch(() => []),
            ]);
            setMaterials(mats); setHistory(hist);
          } catch { /* ignore */ }
          setStep(2);
        }} />
      )}

      {step === 2 && person && (
        <Card title={`Presenting: ${person.fullName}`}>
          <div style={{ display: "flex", gap: 16, alignItems: "flex-start" }}>
            {person.hasPhoto && (
              <img src={personPhotoUrl(person.id)} alt="Person" style={{ width: 120, height: 120, objectFit: "cover", borderRadius: 8, border: "1px solid var(--color-border)" }} />
            )}
            <div style={{ flex: 1 }}>
              <div className="info-banner" style={{ marginTop: 0 }}>
                <strong>{person.fullName}</strong> ({person.personType})
                ? {person.identificationNumber ?? person.guestId}
                {person.phone && <> ? {person.phone}</>}
              </div>
            </div>
          </div>

          <h3 style={{ marginTop: 20 }}>Materials owned by this person</h3>
          {materials.length === 0 ? (
            <p style={{ color: "var(--color-text-muted)" }}>No materials registered under this person.</p>
          ) : (
            <div style={{ display: "grid", gap: 8 }}>
              {materials.map((m) => (
                <button key={m.id} className="btn"
                  style={{ textAlign: "left", justifyContent: "flex-start", padding: 12, height: "auto", flexDirection: "column", alignItems: "flex-start",
                    borderColor: material?.id === m.id ? "var(--color-primary)" : undefined }}
                  onClick={() => setMaterial(m)}>
                  <div style={{ fontWeight: 600 }}>{m.brand} {m.model}</div>
                  <div style={{ fontSize: 13, color: "var(--color-text-muted)" }}>
                    {m.serialNumber && `SN: ${m.serialNumber}`}
                    {m.serialNumber && m.assetTag && " ? "}
                    {m.assetTag && `Asset: ${m.assetTag}`}
                  </div>
                  <div style={{ marginTop: 4, display: "flex", gap: 4, flexWrap: "wrap" }}>
                    <Badge value={m.currentStatus} />
                    <Badge value={m.approvalStatus} />
                    {m.lifecycleStatus !== "ACTIVE" && <Badge value={m.lifecycleStatus} />}
                  </div>
                </button>
              ))}
            </div>
          )}

          {history.length > 0 && (
            <>
              <h3 style={{ marginTop: 20 }}>Recent movements</h3>
              <ul style={{ fontSize: 13, color: "var(--color-text-muted)" }}>
                {history.map((t) => (
                  <li key={t.id}>
                    {new Date(t.transactionTime).toLocaleString()} ? {t.type} {t.status}
                    {t.blockReason && ` (${t.blockReason})`}
                    {t.material && ` ? ${t.material}`}
                  </li>
                ))}
              </ul>
            </>
          )}

          <div style={{ marginTop: 16 }}>
            <label className="checkbox-label">
              <input type="checkbox" checked={identityVerified} onChange={(e) => setIdentityVerified(e.target.checked)} />
              <span>{t.gate.identityVerified}</span>
            </label>
          </div>

          <div style={{ display: "flex", gap: 8, marginTop: 20 }}>
            <Button onClick={resetFlow}>Cancel</Button>
            <Button variant="primary" disabled={!identityVerified || !material} onClick={() => setStep(3)}>Next</Button>
          </div>
        </Card>
      )}

      {step === 3 && material && (
        <Card title="Confirm the physical identifier">
          <div className="info-banner" style={{ marginTop: 0, marginBottom: 16 }}>
            Confirm the serial number or asset tag matches the record.
          </div>
          <div style={{ display: "grid", gridTemplateColumns: "repeat(auto-fit, minmax(200px, 1fr))", gap: 12, marginBottom: 16 }}>
            <div><div className="form-label">Serial number</div><strong style={{ fontSize: 20 }}>{material.serialNumber ?? "?"}</strong></div>
            <div><div className="form-label">Asset tag</div><strong style={{ fontSize: 20 }}>{material.assetTag ?? "?"}</strong></div>
            <div><div className="form-label">Alternative description</div><strong>{material.alternativeDescription ?? "?"}</strong></div>
          </div>
          <label className="checkbox-label">
            <input type="checkbox" checked={identifierConfirmed} onChange={(e) => setIdentifierConfirmed(e.target.checked)} />
            <span>{t.gate.identifierConfirmed}</span>
          </label>
          <Field label="Notes (optional)"><Input value={notes} onChange={(e) => setNotes(e.target.value)} /></Field>
          <div style={{ display: "flex", gap: 8, marginTop: 20 }}>
            <Button onClick={() => setStep(2)}>Back</Button>
            <Button variant="primary" disabled={!identifierConfirmed || busy} loading={busy} onClick={submit}>
              {type === "ENTRY" ? "Record entry" : "Record exit"}
            </Button>
          </div>
        </Card>
      )}

      {step === 4 && material && (
        <Card title="Paper authorization required">
          <div className="warning-banner" style={{ marginTop: 0 }}>{authError}</div>
          <label className="checkbox-label">
            <input type="checkbox" checked={authorizationVerified} onChange={(e) => setAuthorizationVerified(e.target.checked)} />
            <span>{t.gate.authorizationVerified}</span>
          </label>
          <Field label="Authorization document number" required>
            <Input value={authorizationDocumentNumber} onChange={(e) => setAuthorizationDocumentNumber(e.target.value)} />
          </Field>
          <div style={{ display: "flex", gap: 8, marginTop: 20 }}>
            <Button onClick={() => { setStep(3); setNeedsAuthorization(false); setAuthError(null); }}>Back</Button>
            <Button variant="primary" disabled={!authorizationVerified || !authorizationDocumentNumber.trim() || busy} loading={busy} onClick={submit}>
              Confirm exit with authorization
            </Button>
          </div>
        </Card>
      )}

      {step === 5 && result && material && (
        <GateResultView result={result} onNext={resetFlow} />
      )}
    </div>
  );
}

function PersonFirstStep({ onIdentified }: { onIdentified: (p: Person) => void }) {
  const [q, setQ] = useState("");
  const [rows, setRows] = useState<Person[]>([]);
  const [searching, setSearching] = useState(false);
  const [searched, setSearched] = useState(false);
  const toast = useToast();

  async function search() {
    if (!q.trim()) { toast.error("Enter a name or ID"); return; }
    setSearching(true); setSearched(true);
    try { setRows(await searchPersons(q.trim())); }
    catch (e: any) { toast.error(e?.message ?? "Search failed"); }
    finally { setSearching(false); }
  }

  return (
    <Card title="Step 1 ? Identify the person">
      <p style={{ color: "var(--color-text-muted)", marginTop: 0 }}>
        Type the Student ID, Staff ID, Guest ID, or name. Then select the person.
      </p>
      <form onSubmit={(e) => { e.preventDefault(); search(); }} style={{ display: "flex", gap: 8, marginBottom: 16, flexWrap: "wrap" }}>
        <Input placeholder="Student ID / Staff ID / Guest ID / name" value={q} onChange={(e) => setQ(e.target.value)} style={{ flex: 1, minWidth: 240 }} autoFocus />
        <Button type="submit" loading={searching}>Search</Button>
      </form>
      {searching ? <Spinner /> : !searched ? <p style={{ color: "var(--color-text-muted)" }}>Enter the ID and click Search.</p>
        : rows.length === 0 ? <p style={{ color: "var(--color-text-muted)" }}>No person found.</p>
        : <div style={{ display: "grid", gap: 8 }}>
            {rows.map((p) => (
              <button key={p.id} className="btn"
                style={{ textAlign: "left", justifyContent: "flex-start", padding: 12, height: "auto", flexDirection: "column", alignItems: "flex-start" }}
                onClick={() => onIdentified(p)}>
                <div style={{ display: "flex", alignItems: "center", gap: 12 }}>
                  {p.hasPhoto && <img src={personPhotoUrl(p.id)} alt="" style={{ width: 48, height: 48, borderRadius: 24, objectFit: "cover" }} />}
                  <div>
                    <div style={{ fontWeight: 600 }}>{p.fullName}</div>
                    <div style={{ fontSize: 13, color: "var(--color-text-muted)" }}>
                      {p.personType} ? {p.identificationNumber ?? p.guestId}
                    </div>
                  </div>
                </div>
              </button>
            ))}
          </div>
      }
    </Card>
  );
}

function GateResultView({ result, onNext }: { result: GateResult; onNext: () => void }) {
  const isSuccess = result.status === "SUCCESS";
  return (
    <div>
      <div className={`gate-result ${isSuccess ? "success" : "blocked"}`} role="status" aria-live="polite">
        <h3>{isSuccess ? "? Movement recorded" : "Movement blocked"}</h3>
        {!isSuccess && result.blockReason && <div className="reason"><strong>Reason:</strong> {t.blockReason[result.blockReason]}</div>}
        {!isSuccess && result.message && <div className="reason">{result.message}</div>}
        {result.currentStatus && <div className="status-line">Material status is now: <Badge value={result.currentStatus} /></div>}
      </div>
      <div style={{ marginTop: 20, display: "flex", gap: 12 }}>
        <Button variant="primary" onClick={onNext}>Next transaction</Button>
      </div>
    </div>
  );
}
