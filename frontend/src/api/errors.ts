export interface ApiErrorBody {
  status: number;
  message: string;
  timestamp: string;
}

export class ApiError extends Error {
  readonly status: number;
  readonly body: ApiErrorBody | null;

  constructor(status: number, message: string, body: ApiErrorBody | null) {
    super(message);
    this.name = "ApiError";
    this.status = status;
    this.body = body;
  }

  static fromAxios(err: unknown): ApiError {
    // eslint-disable-next-line @typescript-eslint/no-explicit-any
    const anyErr = err as any;
    if (anyErr?.response) {
      const status: number = anyErr.response.status;
      const body = anyErr.response.data as ApiErrorBody | undefined;
      const message = body?.message ?? defaultMessageFor(status) ?? anyErr.message ?? "Request failed";
      return new ApiError(status, message, body ?? null);
    }
    return new ApiError(0, "Network error. Check your connection.", null);
  }
}

export function defaultMessageFor(status: number): string | null {
  switch (status) {
    case 400: return "Some fields are invalid. Please review and try again.";
    case 401: return "Your session expired. Please sign in again.";
    case 403: return "You are not allowed to perform this action.";
    case 404: return "The requested item was not found.";
    case 409: return "This conflicts with an existing record.";
    case 422: return "A business rule prevents this action.";
    case 423: return "This account is temporarily locked. Try again in 5 minutes.";
    case 428: return "This exit requires a verified paper authorization.";
    case 500: case 502: case 503: return "Server error. Please try again shortly.";
    default: return null;
  }
}

export function isBlockedGateResult(err: ApiError): boolean {
  return err.status === 409 && err.body !== null;
}
export function isAuthorizationRequired(err: ApiError): boolean {
  return err.status === 428;
}
