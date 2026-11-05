import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { beforeEach, describe, expect, it, vi } from "vitest";
import { App } from "./App";

vi.mock("./api", async () => {
  const actual = await vi.importActual<typeof import("./api")>("./api");
  return {
    ...actual,
    api: vi.fn((path: string) => {
      if (path === "/api/payments/recurring") {
        return Promise.resolve({ status: 200, data: [] });
      }
      if (path.startsWith("/api/payments")) {
        return Promise.resolve({
          status: 200,
          data: { items: [], page: 0, size: 20, totalElements: 0, totalPages: 0 },
        });
      }
      if (path === "/api/monthly-summaries/current") {
        return Promise.resolve({
          status: 200,
          data: {
            year: 2026,
            month: 10,
            totalIncome: "0.00",
            totalExpense: "0.00",
            netAmount: "0.00",
            emailedAt: null,
            lines: [],
          },
        });
      }
      if (path === "/api/exchange-rates/usd") {
        return Promise.resolve({
          status: 200,
          data: { tryPerUsd: "40.0000", bulletinDate: "2026-10-20", source: "TCMB" },
        });
      }
      return Promise.resolve({ status: 200, data: [] });
    }),
    logout: vi.fn(async () => {
      localStorage.removeItem("accessToken");
    }),
  };
});

describe("App", () => {
  beforeEach(() => {
    localStorage.clear();
  });

  it("shows login when there is no token", () => {
    render(<App />);
    expect(screen.getByRole("heading", { name: "Gelir ve gider tek yerde." })).toBeTruthy();
  });

  it("opens the tracker when the token is already there and can log out", async () => {
    const user = userEvent.setup();
    localStorage.setItem("accessToken", "tok");
    render(<App />);
    expect(await screen.findByRole("heading", { name: "Takip" })).toBeTruthy();

    await user.click(screen.getByRole("button", { name: "Özet" }));
    expect(await screen.findByRole("heading", { name: "Özet" })).toBeTruthy();

    await user.click(screen.getByRole("button", { name: "Çıkış" }));
    expect(await screen.findByRole("heading", { name: "Gelir ve gider tek yerde." })).toBeTruthy();
    expect(localStorage.getItem("accessToken")).toBeNull();
  });
});
