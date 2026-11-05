import { beforeEach, describe, expect, it, vi } from "vitest";
import { api, apiForm, clearToken, errorMessage, getToken, logout, saveToken } from "./api";

function jsonResponse(status: number, body: unknown): Response {
  return new Response(JSON.stringify(body), {
    status,
    headers: { "Content-Type": "application/json" },
  });
}

describe("api", () => {
  beforeEach(() => {
    localStorage.clear();
    vi.restoreAllMocks();
  });

  it("stores and clears the bearer token", () => {
    expect(getToken()).toBeNull();
    saveToken("abc");
    expect(getToken()).toBe("abc");
    clearToken();
    expect(getToken()).toBeNull();
  });

  it("reads an error message", () => {
    expect(errorMessage(new Error("kapalı"))).toBe("kapalı");
    expect(errorMessage("x")).toBe("İstek başarısız");
  });

  it("quotes money fields and sends the bearer token", async () => {
    const fetchMock = vi.spyOn(globalThis, "fetch").mockResolvedValue(
      jsonResponse(200, { status: 200, data: { amount: 10.5, name: "Market" } }),
    );
    saveToken("token-1");

    const body = await api<{ amount: string; name: string }>("/api/payments", {
      method: "POST",
      body: "{\"amount\":\"10.50\"}",
    });

    expect(body.data.amount).toBe("10.5");
    expect(body.data.name).toBe("Market");
    const init = fetchMock.mock.calls[0]?.[1];
    const headers = new Headers(init?.headers);
    expect(headers.get("Authorization")).toBe("Bearer token-1");
    expect(headers.get("Content-Type")).toBe("application/json");
    expect(String(fetchMock.mock.calls[0]?.[0])).toBe("http://api.test/api/payments");
  });

  it("clears the token when the API returns 401", async () => {
    vi.spyOn(globalThis, "fetch").mockResolvedValue(jsonResponse(401, { detail: "oturum bitti" }));
    saveToken("stale");
    const lost = vi.fn();
    window.addEventListener("auth-lost", lost);

    await expect(api("/api/accounts")).rejects.toThrow("oturum bitti");
    expect(getToken()).toBeNull();
    expect(lost).toHaveBeenCalledOnce();
  });

  it("reports a down API and a body that is not JSON", async () => {
    vi.spyOn(globalThis, "fetch").mockRejectedValueOnce(new Error("offline"));
    await expect(api("/api/accounts")).rejects.toThrow("API'ye ulaşılamadı");

    vi.spyOn(globalThis, "fetch").mockResolvedValueOnce(new Response("not-json", { status: 200 }));
    await expect(api("/api/accounts")).rejects.toThrow("API yanıtı okunamadı");
  });

  it("posts form data and still logs out when the request fails", async () => {
    const fetchMock = vi.spyOn(globalThis, "fetch").mockResolvedValueOnce(
      jsonResponse(200, { status: 200, data: { amount: 3 } }),
    );
    saveToken("token-2");
    const form = new FormData();
    const body = await apiForm<{ amount: string }>("/api/payments/receipt", form);
    expect(body.data.amount).toBe("3");
    expect(fetchMock.mock.calls[0]?.[1]).toMatchObject({ method: "POST", body: form });

    fetchMock.mockRejectedValueOnce(new Error("offline"));
    saveToken("token-3");
    await logout();
    expect(getToken()).toBeNull();
  });
});
