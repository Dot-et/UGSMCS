import { client } from "./client";
import type { AuditLogEntry, Page } from "@/types/api";

export async function listAuditLogs(page = 0, size = 50): Promise<Page<AuditLogEntry>> {
  const res = await client.get<Page<AuditLogEntry>>("/api/admin/audit-logs", { params: { page, size } });
  return res.data;
}
