import { client } from "./client";
import type { Category, CategoryInput } from "@/types/api";

export async function listCategories(): Promise<Category[]> {
  const res = await client.get<Category[]>("/api/categories");
  return res.data;
}
export async function getCategory(id: number): Promise<Category> {
  const res = await client.get<Category>(`/api/categories/${id}`);
  return res.data;
}
export async function createCategory(req: CategoryInput): Promise<Category> {
  const res = await client.post<Category>("/api/categories", req);
  return res.data;
}
export async function updateCategory(id: number, req: CategoryInput): Promise<Category> {
  const res = await client.put<Category>(`/api/categories/${id}`, req);
  return res.data;
}
