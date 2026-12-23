import { createContext, useContext, useEffect, useState } from "react";
import type { ReactNode } from "react";
import { login as apiLogin, logout as apiLogout, me as apiMe } from "@/api/auth";
import type { LoginResponse } from "@/types/api";

type AuthContextValue = {
  user: LoginResponse | null;
  loading: boolean;
  login: (username: string, password: string) => Promise<void>;
  logout: () => Promise<void>;
};

const AuthContext = createContext<AuthContextValue | undefined>(undefined);

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<LoginResponse | null>(() => {
    const stored = sessionStorage.getItem("ugsmcs_user");
    return stored ? (JSON.parse(stored) as LoginResponse) : null;
  });
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    apiMe()
      .then((me) => {
        setUser({ username: me.username, role: me.role });
      })
      .catch(() => {
        /* not logged in */
      })
      .finally(() => setLoading(false));
  }, []);

  async function login(username: string, password: string) {
    const response = await apiLogin({ username, password });
    setUser(response);
    sessionStorage.setItem("ugsmcs_user", JSON.stringify(response));
  }

  async function logout() {
    try { await apiLogout(); } catch { /* ignore */ }
    setUser(null);
    sessionStorage.removeItem("ugsmcs_user");
  }

  useEffect(() => {
    const handler = () => {
      setUser(null);
      sessionStorage.removeItem("ugsmcs_user");
    };
    window.addEventListener("auth-expired", handler);
    return () => window.removeEventListener("auth-expired", handler);
  }, []);

  return (
    <AuthContext.Provider value={{ user, loading, login, logout }}>
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth(): AuthContextValue {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error("useAuth must be used inside AuthProvider");
  return ctx;
}
