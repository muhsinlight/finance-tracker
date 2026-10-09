import type { ApiResponse } from "./types";

const MONEY_FIELD = /"(amount|balance|openingBalance|totalAmount|totalIncome|totalExpense|netAmount|tryPerUsd)"\s*:\s*(-?\d+(?:\.\d+)?)/g;

type ApiOptions = {
  method?: string;
  body?: string;
  headers?: Record<string, string>;
};

type ProblemBody = {
  detail?: string;
};

function tokenKey(): string {
  const key = import.meta.env.VITE_TOKEN_KEY;
  if (!key) {
    throw new Error("VITE_TOKEN_KEY tanımlı değil");
  }
  return key;
}

export function getToken(): string | null {
  return localStorage.getItem(tokenKey());
}

export function saveToken(token: string) {
  localStorage.setItem(tokenKey(), token);
}

export function clearToken() {
  localStorage.removeItem(tokenKey());
}

export function errorMessage(err: unknown): string {
  if (err instanceof Error) {
    return err.message;
  }
  return "İstek başarısız";
}

function apiBase(): string {
  if (!("VITE_API_BASE" in import.meta.env)) {
    throw new Error("VITE_API_BASE tanımlı değil");
  }
  return String(import.meta.env.VITE_API_BASE).replace(/\/$/, "");
}

function quoteMoney(text: string): string {
  return text.replace(MONEY_FIELD, (_match, key: string, raw: string) => `"${key}":"${raw}"`);
}

export async function api<T>(path: string, options: ApiOptions = {}): Promise<ApiResponse<T>> {
  const headers: Record<string, string> = { ...(options.headers || {}) };
  if (options.body !== undefined) {
    headers["Content-Type"] = "application/json";
  }
  const token = getToken();
  if (token) {
    headers.Authorization = "Bearer " + token;
  }

  const base = apiBase();
  let response: Response;
  try {
    response = await fetch(base + path, { ...options, headers });
  } catch {
    throw new Error("API'ye ulaşılamadı");
  }

  const text = await response.text();
  let body: unknown = null;
  if (text) {
    try {
      body = JSON.parse(quoteMoney(text));
    } catch {
      throw new Error("API yanıtı okunamadı");
    }
  }

  if (!response.ok) {
    if (response.status === 401 && token) {
      clearToken();
      window.dispatchEvent(new Event("auth-lost"));
    }
    const problem = body as ProblemBody | null;
    const detail = problem && problem.detail ? problem.detail : "İstek başarısız";
    throw new Error(detail);
  }
  return body as ApiResponse<T>;
}

export async function apiForm<T>(path: string, body: FormData): Promise<ApiResponse<T>> {
  const headers: Record<string, string> = {};
  const token = getToken();
  if (token) {
    headers.Authorization = "Bearer " + token;
  }
  const base = apiBase();
  let response: Response;
  try {
    response = await fetch(base + path, { method: "POST", body, headers });
  } catch {
    throw new Error("API'ye ulaşılamadı");
  }
  const text = await response.text();
  let parsed: unknown = null;
  if (text) {
    try {
      parsed = JSON.parse(quoteMoney(text));
    } catch {
      throw new Error("API yanıtı okunamadı");
    }
  }
  if (!response.ok) {
    if (response.status === 401 && token) {
      clearToken();
      window.dispatchEvent(new Event("auth-lost"));
    }
    const problem = parsed as ProblemBody | null;
    const detail = problem && problem.detail ? problem.detail : "İstek başarısız";
    throw new Error(detail);
  }
  return parsed as ApiResponse<T>;
}

export async function logout() {
  try {
    await api<string>("/api/auth/logout", { method: "POST" });
  } catch {
    // Çıkışta token yine silinir.
  } finally {
    clearToken();
  }
}
