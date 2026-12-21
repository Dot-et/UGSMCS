import { useState } from "react";
import { NavLink, Outlet, useNavigate } from "react-router-dom";
import { useAuth } from "@/auth/AuthContext";

export function Layout() {
  const { user, logout } = useAuth();
  const navigate = useNavigate();
  const [mobileOpen, setMobileOpen] = useState(false);

  async function onLogout() {
    await logout();
    navigate("/login");
  }

  if (!user) return null;

  return (
    <div className="layout">
      <aside className={mobileOpen ? "sidebar open" : "sidebar"}>
        <h2>UGSMCS</h2>
        <div className="brand-sub">Debre Berhan University</div>
        <NavLink to="/dashboard" onClick={() => setMobileOpen(false)}>Dashboard</NavLink>

        <div className="section">Gate Operations</div>
        <NavLink to="/persons" onClick={() => setMobileOpen(false)}>Persons</NavLink>
        <NavLink to="/materials" onClick={() => setMobileOpen(false)}>Materials</NavLink>
        <NavLink to="/gate" onClick={() => setMobileOpen(false)}>Gate entry / exit</NavLink>
        <NavLink to="/history" onClick={() => setMobileOpen(false)}>History</NavLink>

        {user.role === "ADMINISTRATOR" && (
          <>
            <div className="section">Administration</div>
            <NavLink to="/admin/users" onClick={() => setMobileOpen(false)}>Security Officers</NavLink>
            <NavLink to="/admin/categories" onClick={() => setMobileOpen(false)}>Categories</NavLink>
            <NavLink to="/admin/authorization" onClick={() => setMobileOpen(false)}>Authorization Rules</NavLink>
            <NavLink to="/admin/entities" onClick={() => setMobileOpen(false)}>Responsible Entities</NavLink>
            <NavLink to="/admin/pending-materials" onClick={() => setMobileOpen(false)}>Pending Approvals</NavLink>
            <NavLink to="/admin/audit-logs" onClick={() => setMobileOpen(false)}>Audit Log</NavLink>
          </>
        )}
      </aside>

      <main className="main">
        <div className="topbar">
          <div style={{ display: "flex", alignItems: "center" }}>
            <button className="mobile-toggle" onClick={() => setMobileOpen(!mobileOpen)}>?</button>
            <h1>UGSMCS</h1>
          </div>
          <div className="user-info">
            <div className="user-badge">
              <span className="username">{user.username}</span>
              <span className={`role-pill ${user.role}`}>{user.role === "ADMINISTRATOR" ? "Admin" : "Officer"}</span>
            </div>
            <button onClick={onLogout}>Log out</button>
          </div>
        </div>
        <Outlet />
      </main>
    </div>
  );
}
