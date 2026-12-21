import { client } from "./client";
import type { ApprovalStatus, LifecycleChangeRequest, Material, MaterialInput, StatusCorrectionRequest } from "@/types/api";

export async function searchMaterials(q?: string, approvalStatus?: ApprovalStatus): Promise<Material[]> {
  const params: Record<string, string> = {};
  if (q) params.q = q;
  if (approvalStatus) params.approvalStatus = approvalStatus;
  const res = await client.get<Material[]>("/api/materials", { params });
  return res.data;
}
export async function getMaterial(id: number): Promise<Material> {
  const res = await client.get<Material>(`/api/materials/${id}`);
  return res.data;
}
export async function registerMaterial(req: MaterialInput): Promise<Material> {
  const res = await client.post<Material>("/api/materials", req);
  return res.data;
}
export async function approveMaterial(id: number): Promise<Material> {
  const res = await client.post<Material>(`/api/admin/materials/${id}/approve`);
  return res.data;
}
export async function rejectMaterial(id: number): Promise<Material> {
  const res = await client.post<Material>(`/api/admin/materials/${id}/reject`);
  return res.data;
}
export async function deactivateMaterial(id: number): Promise<Material> {
  const res = await client.post<Material>(`/api/admin/materials/${id}/deactivate`);
  return res.data;
}
export async function setLifecycle(id: number, req: LifecycleChangeRequest): Promise<Material> {
  const res = await client.put<Material>(`/api/admin/materials/${id}/lifecycle`, req);
  return res.data;
}
export async function correctStatus(id: number, req: StatusCorrectionRequest): Promise<Material> {
  const res = await client.put<Material>(`/api/admin/materials/${id}/status`, req);
  return res.data;
}

export async function listByPerson(personId: number): Promise<Material[]> {
  const res = await client.get<Material[]>(`/api/materials/by-person/${personId}`);
  return res.data;
}
