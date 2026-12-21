import { useState } from "react";
import { Modal } from "./Modal";
import { Button } from "./Button";

interface ConfirmDialogProps {
  open: boolean;
  onClose: () => void;
  onConfirm: (reason?: string) => void;
  title: string;
  message: string;
  confirmLabel?: string;
  danger?: boolean;
  requireReason?: boolean;
}

export function ConfirmDialog({ open, onClose, onConfirm, title, message, confirmLabel = "Confirm", danger, requireReason }: ConfirmDialogProps) {
  const [reason, setReason] = useState("");

  function handleConfirm() {
    onConfirm(requireReason ? reason : undefined);
    setReason("");
  }

  return (
    <Modal
      open={open}
      onClose={onClose}
      title={title}
      footer={
        <>
          <Button onClick={onClose}>Cancel</Button>
          <Button variant={danger ? "danger" : "primary"} onClick={handleConfirm} disabled={requireReason && !reason.trim()}>
            {confirmLabel}
          </Button>
        </>
      }
    >
      <p>{message}</p>
      {requireReason && (
        <div className="form-field" style={{ marginTop: 12 }}>
          <label className="form-label">Reason (required)</label>
          <textarea value={reason} onChange={(e) => setReason(e.target.value)} rows={3} />
        </div>
      )}
    </Modal>
  );
}
