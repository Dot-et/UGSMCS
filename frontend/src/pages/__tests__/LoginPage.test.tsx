import { describe, it, expect, vi } from "vitest";
import { render, screen, fireEvent } from "@testing-library/react";
import { MemoryRouter } from "react-router-dom";
import { LoginPage } from "../LoginPage";

// Mock the AuthContext hook so we can drive `login` behaviour
vi.mock("@/auth/AuthContext", () => {
  const login = vi.fn();
  return { useAuth: () => ({ login, loading: false, logout: vi.fn(), user: null }) };
});

describe("LoginPage", () => {
  it("renders username, password and the sign-in button", () => {
    render(<MemoryRouter><LoginPage /></MemoryRouter>);
    expect(screen.getByLabelText(/username/i)).toBeInTheDocument();
    expect(screen.getByLabelText(/password/i)).toBeInTheDocument();
    expect(screen.getByRole("button", { name: /sign in/i })).toBeInTheDocument();
  });

  it("submits the form with the entered credentials", async () => {
    const { useAuth } = await import("@/auth/AuthContext");
    const login = useAuth().login as ReturnType<typeof vi.fn>;
    login.mockResolvedValueOnce(undefined);

    render(<MemoryRouter><LoginPage /></MemoryRouter>);
    fireEvent.change(screen.getByLabelText(/username/i), { target: { value: "admin" } });
    fireEvent.change(screen.getByLabelText(/password/i), { target: { value: "secret" } });
    fireEvent.click(screen.getByRole("button", { name: /sign in/i }));

    expect(login).toHaveBeenCalledWith("admin", "secret");
  });
});
