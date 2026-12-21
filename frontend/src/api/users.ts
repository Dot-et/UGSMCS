import { client } from "./client";
import type { CreateUserRequest, ResetPasswordRequest, UpdateUserStatusRequest, User } from "@/types/api";

export async function listUsers(): Promise<User[]> {
  const res = await client.get<User[]>("/api/admin/users");
  return res.data;
}
export async function createUser(req: CreateUserRequest): Promise<User> {
  const res = await client.post<User>("/api/admin/users", req);
  return res.data;
}
export async function setUserStatus(id: number, req: UpdateUserStatusRequest): Promise<User> {
  const res = await client.put<User>(`/api/admin/users/${id}/status`, req);
  return res.data;
}
export async function resetUserPassword(id: number, req: ResetPasswordRequest): Promise<void> {
  await client.put(`/api/admin/users/${id}/password`, req);
}
