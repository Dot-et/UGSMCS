import { describe, it, expect } from "vitest";
import { ApiError, defaultMessageFor } from "./errors";

describe("errors", () => {
  it("maps 401 to a session expired message", () => {
    expect(defaultMessageFor(401)).toMatch(/session/i);
  });
  it("maps 403 to a not-allowed message", () => {
    expect(defaultMessageFor(403)).toMatch(/not allowed/i);
  });
  it("maps 423 to a locked message", () => {
    expect(defaultMessageFor(423)).toMatch(/locked/i);
  });
  it("maps 428 to an authorization message", () => {
    expect(defaultMessageFor(428)).toMatch(/authorization/i);
  });
  it("builds ApiError with status and body", () => {
    const err = new ApiError(409, "conflict", { status: 409, message: "conflict", timestamp: "2026-01-01" });
    expect(err.status).toBe(409);
    expect(err.body?.message).toBe("conflict");
  });
});
