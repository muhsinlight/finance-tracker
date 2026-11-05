import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { beforeEach, describe, expect, it, vi } from "vitest";
import type { Account } from "../types";
import { AccountsPage } from "./AccountsPage";

vi.mock("../api", () => ({
  api: vi.fn(),
  errorMessage: (err: unknown) => (err instanceof Error ? err.message : "İstek başarısız"),
}));

import { api } from "../api";

const apiMock = vi.mocked(api);

const cash: Account = {
  id: 1,
  name: "Cüzdan",
  type: "CASH",
  currency: "TRY",
  openingBalance: "0.00",
  balance: "10.00",
};

describe("AccountsPage", () => {
  beforeEach(() => {
    apiMock.mockReset();
  });

  it("lists accounts and creates one", async () => {
    const user = userEvent.setup();
    apiMock.mockImplementation((path: string, options?: { method?: string }) => {
      if (options?.method === "POST") {
        return Promise.resolve({ status: 201, data: cash });
      }
      if (path === "/api/accounts" && apiMock.mock.calls.length > 1) {
        return Promise.resolve({ status: 200, data: [cash] });
      }
      return Promise.resolve({ status: 200, data: [] });
    });

    render(<AccountsPage />);
    expect(await screen.findByText("Hesap yok. Hesap ekle ile aç.")).toBeTruthy();

    await user.click(screen.getByRole("button", { name: "Hesap ekle" }));
    await user.type(screen.getByLabelText("Ad"), "Cüzdan");
    await user.click(screen.getByRole("button", { name: "Ekle" }));

    expect(await screen.findByText("Cüzdan")).toBeTruthy();
    expect(apiMock).toHaveBeenCalledWith("/api/accounts", {
      method: "POST",
      body: JSON.stringify({ name: "Cüzdan", type: "CASH", openingBalance: "0.00" }),
    });
  });

  it("deletes after confirm", async () => {
    const user = userEvent.setup();
    vi.spyOn(window, "confirm").mockReturnValue(true);
    apiMock.mockResolvedValue({ status: 200, data: [cash] });

    render(<AccountsPage />);
    await user.click(await screen.findByRole("button", { name: "Sil" }));

    expect(apiMock).toHaveBeenCalledWith("/api/accounts/1", { method: "DELETE" });
  });
});
