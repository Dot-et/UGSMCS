import { useState } from "react";
import { useNavigate } from "react-router-dom";
import { registerPerson, uploadPersonPhoto } from "@/api/persons";
import type { PersonType } from "@/types/api";

export function PersonRegisterPage() {
  const navigate = useNavigate();
  const [personType, setPersonType] = useState<PersonType>("GUEST");
  const [fullName, setFullName] = useState("");
  const [identificationNumber, setIdentificationNumber] = useState("");
  const [phone, setPhone] = useState("");
  const [identityVerified, setIdentityVerified] = useState(false);
  const [photoBlob, setPhotoBlob] = useState<Blob | null>(null);
  const [photoPreview, setPhotoPreview] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [saving, setSaving] = useState(false);

  function handlePhotoFile(file: File) {
    setPhotoBlob(file);
    setPhotoPreview(URL.createObjectURL(file));
  }

  async function handleSubmit(e: React.FormEvent) {
    e.preventDefault();
    setError(null);
    setSaving(true);
    try {
      const created = await registerPerson({
        personType,
        fullName,
        identificationNumber: identificationNumber || null,
        identityDocumentType: null,
        identityDocumentNumber: null,
        phone: phone || null,
        identityVerified,
      });
      if (photoBlob) {
        await uploadPersonPhoto(created.id, photoBlob);
      }
      navigate(`/persons/${created.id}`);
    } catch (err: any) {
      setError(err?.response?.data?.message ?? "Failed to save person");
    } finally {
      setSaving(false);
    }
  }

  return (
    <form onSubmit={handleSubmit} style={{ maxWidth: 700 }}>
      <h2>Register person</h2>

      <div style={{ marginBottom: 12 }}>
        <label>Person type</label>
        <select
          value={personType}
          onChange={(e) => setPersonType(e.target.value as PersonType)}
          style={{ display: "block", width: "100%", padding: 8 }}
        >
          <option value="STUDENT">Student</option>
          <option value="STAFF">Staff</option>
          <option value="GUEST">Guest</option>
        </select>
      </div>

      <div style={{ marginBottom: 12 }}>
        <label>Full name *</label>
        <input
          value={fullName}
          onChange={(e) => setFullName(e.target.value)}
          required
          style={{ display: "block", width: "100%", padding: 8 }}
        />
      </div>

      <div style={{ marginBottom: 12 }}>
        <label>Identification number (Student/Staff ID) *</label>
        <input
          value={identificationNumber}
          onChange={(e) => setIdentificationNumber(e.target.value)}
          style={{ display: "block", width: "100%", padding: 8 }}
        />
      </div>

      <div style={{ marginBottom: 12 }}>
        <label>Phone (optional)</label>
        <input
          value={phone}
          onChange={(e) => setPhone(e.target.value)}
          style={{ display: "block", width: "100%", padding: 8 }}
        />
      </div>

      <div style={{ marginBottom: 12 }}>
        <label>
          <input
            type="checkbox"
            checked={identityVerified}
            onChange={(e) => setIdentityVerified(e.target.checked)}
          />{" "}
          I checked the ID card / identity document
        </label>
      </div>

      <div style={{ marginBottom: 12, padding: 12, border: "1px solid #e2e8f0", borderRadius: 8 }}>
        <div style={{ fontWeight: 600, marginBottom: 8 }}>
          Photograph (optional ? recommended)
        </div>

        <label style={{ display: "inline-block", cursor: "pointer" }}>
          <input
            type="file"
            accept="image/*"
            capture="user"
            style={{ display: "none" }}
            onChange={(e) => {
              const f = e.target.files?.[0];
              if (f) handlePhotoFile(f);
            }}
          />
          <span
            style={{
              display: "inline-block",
              padding: "8px 16px",
              border: "1px solid #cbd5e1",
              borderRadius: 6,
              background: "#fff",
            }}
          >
            Choose photo / Open camera
          </span>
        </label>

        {photoPreview && (
          <div style={{ marginTop: 12 }}>
            <img
              src={photoPreview}
              alt="Person photograph preview"
              style={{ width: 200, height: 200, objectFit: "cover", borderRadius: 8 }}
            />
          </div>
        )}
      </div>

      {error && (
        <div style={{ color: "#b91c1c", marginBottom: 12 }}>{error}</div>
      )}

      <div style={{ display: "flex", gap: 8 }}>
        <button type="button" onClick={() => navigate(-1)}>Cancel</button>
        <button type="submit" disabled={saving}>
          {saving ? "Saving…" : "Save person"}
        </button>
      </div>
    </form>
  );
}

export default PersonRegisterPage;
