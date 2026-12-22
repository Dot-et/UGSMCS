import { client } from "./client";
import type { Person, PersonInput, PersonUpdateInput } from "../types/api";

export async function searchPersons(q?: string): Promise<Person[]> {
  const res = await client.get<Person[]>("/api/persons", {
    params: q ? { q } : undefined,
  });
  return res.data;
}

export async function getPerson(id: number): Promise<Person> {
  const res = await client.get<Person>(`/api/persons/${id}`);
  return res.data;
}

export async function registerPerson(req: PersonInput): Promise<Person> {
  const res = await client.post<Person>("/api/persons", req);
  return res.data;
}

export async function updatePerson(
  id: number,
  req: PersonUpdateInput
): Promise<Person> {
  const res = await client.put<Person>(`/api/persons/${id}`, req);
  return res.data;
}

export async function deactivatePerson(id: number): Promise<Person> {
  const res = await client.post<Person>(
    `/api/admin/persons/${id}/deactivate`
  );
  return res.data;
}

export async function uploadPersonPhoto(
  id: number,
  blob: Blob
): Promise<void> {
  const form = new FormData();
  form.append("file", blob, "photo.jpg");
  await client.post(`/api/persons/${id}/photograph`, form, {
    headers: { "Content-Type": "multipart/form-data" },
  });
}

export function personPhotoUrl(id: number): string {
  const base = import.meta.env.VITE_API_BASE_URL || "";
  return `${base}/api/persons/${id}/photograph`;
}