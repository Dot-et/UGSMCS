import { client } from "./client";
import type { ChangePasswordRequest, LoginRequest, LoginResponse, MeResponse } from "@/types/api";

export async function login(req: LoginRequest): Promise<LoginResponse> {
  const res = await client.post<LoginResponse>("/api/auth/login", req);
  return res.data;
}
export async function logout(): Promise<void> { await client.post("/api/auth/logout"); }
export async function me(): Promise<MeResponse> {
  const res = await client.get<MeResponse>("/api/auth/me");
  return res.data;
}
export async function changePassword(req: ChangePasswordRequest): Promise<void> {
  await client.post("/api/auth/change-password", req);
}
