import { client } from "./client";
import type { EntityInput, ResponsibleEntity } from "@/types/api";

export async function listEntities(): Promise<ResponsibleEntity[]> {
  const res = await client.get<ResponsibleEntity[]>("/api/entities");
  return res.data;
}
export async function createEntity(req: EntityInput): Promise<ResponsibleEntity> {
  const res = await client.post<ResponsibleEntity>("/api/admin/entities", req);
  return res.data;
}
