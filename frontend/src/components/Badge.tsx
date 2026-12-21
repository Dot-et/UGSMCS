interface BadgeProps {
  value: string;
  label?: string;
}

const KNOWN_GOOD = new Set(["SUCCESS", "INSIDE", "APPROVED", "ACTIVE", "OPENING", "ENABLED"]);
const KNOWN_BAD = new Set(["BLOCKED", "REJECTED", "OUTSIDE", "LOST", "STOLEN", "DISABLED"]);
const KNOWN_WARN = new Set(["PENDING", "TRANSFERRED"]);
const KNOWN_INFO = new Set(["GATE", "INFO"]);

export function Badge({ value, label }: BadgeProps) {
  let cls = "badge-neutral";
  if (KNOWN_GOOD.has(value)) cls = "badge-success";
  else if (KNOWN_BAD.has(value)) cls = "badge-danger";
  else if (KNOWN_WARN.has(value)) cls = "badge-warning";
  else if (KNOWN_INFO.has(value)) cls = "badge-info";
  return <span className={`badge ${cls}`}>{label ?? value}</span>;
}
