import { Link } from "react-router-dom";
import { useAuth } from "@/auth/AuthContext";

export function Dashboard() {
  const { user } = useAuth();
  if (!user) return null;

  const isAdmin = user.role === "ADMINISTRATOR";

  return (
    <div>
      <div className="card">
        <h2>Welcome, {user.username}</h2>
        <p style={{ margin: 0 }}>
          Signed in as <strong>{user.role.replace("_", " ")}</strong>
        </p>
      </div>

      <div className="card">
        <h2>Quick actions</h2>
        <div style={{ display: "grid", gridTemplateColumns: "repeat(auto-fill, minmax(200px, 1fr))", gap: 12 }}>
          <Link to="/gate" className="btn primary" style={{ textAlign: "center" }}>Gate entry / exit</Link>
          <Link to="/persons" className="btn" style={{ textAlign: "center" }}>Persons</Link>
          <Link to="/materials" className="btn" style={{ textAlign: "center" }}>Materials</Link>
          <Link to="/history" className="btn" style={{ textAlign: "center" }}>Transaction history</Link>
          {isAdmin && (
            <>
              <Link to="/admin/users" className="btn" style={{ textAlign: "center" }}>Security Officers</Link>
              <Link to="/admin/authorization" className="btn" style={{ textAlign: "center" }}>Authorization Rules</Link>
              <Link to="/admin/pending-materials" className="btn" style={{ textAlign: "center" }}>Pending Approvals</Link>
              <Link to="/admin/audit-logs" className="btn" style={{ textAlign: "center" }}>Audit Log</Link>
            </>
          )}
        </div>
      </div>
    </div>
  );
}
