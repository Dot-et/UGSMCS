import { client } from "./client";
import type { AuthorizationRule, UpdateAuthorizationRuleRequest } from "@/types/api";

export async function listRules(): Promise<AuthorizationRule[]> {
  const res = await client.get<AuthorizationRule[]>("/api/authorization-rules");
  return res.data;
}
export async function setRule(categoryId: number, req: UpdateAuthorizationRuleRequest): Promise<AuthorizationRule> {
  const res = await client.put<AuthorizationRule>(`/api/admin/authorization-rules/${categoryId}`, req);
  return res.data;
}
