import { client } from "./client";
import type { GateRequest, GateResult } from "@/types/api";

export async function recordEntry(req: GateRequest): Promise<GateResult> {
  const res = await client.post<GateResult>("/api/gate/entry", req);
  return res.data;
}
export async function recordExit(req: GateRequest): Promise<GateResult> {
  const res = await client.post<GateResult>("/api/gate/exit", req);
  return res.data;
}
