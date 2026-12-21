import { client } from "./client";
import type { Page, Transaction } from "@/types/api";

export async function listTransactions(
  materialId?: number,
  page = 0,
  size = 50,
): Promise<Transaction[] | Page<Transaction>> {
  const params: Record<string, string | number> = { page, size };
  if (materialId !== undefined) params.materialId = materialId;
  const res = await client.get<Transaction[] | Page<Transaction>>(
    "/api/transactions",
    { params },
  );
  return res.data;
}

export async function listByPerson(
  personId: number,
  page = 0,
  size = 20,
): Promise<Transaction[]> {
  const res = await client.get<Transaction[]>(
    `/api/transactions/by-person/${personId}`,
    { params: { page, size } },
  );
  return res.data;
}
