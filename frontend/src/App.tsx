import { BrowserRouter, Navigate, Route, Routes } from "react-router-dom";
import { AuthProvider } from "@/auth/AuthContext";
import { RequireAuth, RequireAdmin } from "@/auth/RequireAuth";
import { Layout } from "@/layout/Layout";
import { LoginPage } from "@/pages/LoginPage";
import { Dashboard } from "@/pages/Dashboard";
import { GatePage } from "@/pages/gate/GatePage";
import { PersonListPage } from "@/pages/persons/PersonListPage";
import PersonRegisterPage from "@/pages/persons/PersonRegisterPage";
import { PersonDetailPage } from "@/pages/persons/PersonDetailPage";
import { MaterialListPage } from "@/pages/materials/MaterialListPage";
import { MaterialRegisterPage } from "@/pages/materials/MaterialRegisterPage";
import { MaterialDetailPage } from "@/pages/materials/MaterialDetailPage";
import { HistoryPage } from "@/pages/history/HistoryPage";
import { UsersAdminPage } from "@/pages/admin/UsersAdminPage";
import { CategoriesAdminPage } from "@/pages/admin/CategoriesAdminPage";
import { AuthorizationAdminPage } from "@/pages/admin/AuthorizationAdminPage";
import { EntitiesAdminPage } from "@/pages/admin/EntitiesAdminPage";
import { PendingMaterialsPage } from "@/pages/admin/PendingMaterialsPage";
import { AuditLogPage } from "@/pages/admin/AuditLogPage";
import { ToastProvider } from "@/components/Toast";

export default function App() {
  return (
    <BrowserRouter>
      <AuthProvider>
        <ToastProvider>
          <Routes>
            <Route path="/login" element={<LoginPage />} />
            <Route element={<RequireAuth />}>
              <Route element={<Layout />}>
                <Route path="/dashboard" element={<Dashboard />} />
                <Route path="/gate" element={<GatePage />} />
                <Route path="/persons" element={<PersonListPage />} />
                <Route path="/persons/new" element={<PersonRegisterPage />} />
                <Route path="/persons/:id" element={<PersonDetailPage />} />
                <Route path="/materials" element={<MaterialListPage />} />
                <Route path="/materials/new" element={<MaterialRegisterPage />} />
                <Route path="/materials/:id" element={<MaterialDetailPage />} />
                <Route path="/history" element={<HistoryPage />} />

                <Route element={<RequireAdmin />}>
                  <Route path="/admin/users" element={<UsersAdminPage />} />
                  <Route path="/admin/categories" element={<CategoriesAdminPage />} />
                  <Route path="/admin/authorization" element={<AuthorizationAdminPage />} />
                  <Route path="/admin/entities" element={<EntitiesAdminPage />} />
                  <Route path="/admin/pending-materials" element={<PendingMaterialsPage />} />
                  <Route path="/admin/audit-logs" element={<AuditLogPage />} />
                </Route>

                <Route path="/" element={<Navigate to="/dashboard" replace />} />
              </Route>
            </Route>
            <Route path="*" element={<Navigate to="/dashboard" replace />} />
          </Routes>
        </ToastProvider>
      </AuthProvider>
    </BrowserRouter>
  );
}
