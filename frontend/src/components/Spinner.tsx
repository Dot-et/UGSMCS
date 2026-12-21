export function Spinner({ label }: { label?: string }) {
  return (
    <div className="loading">
      <div className="spinner"></div>
      {label && <span>{label}</span>}
    </div>
  );
}
