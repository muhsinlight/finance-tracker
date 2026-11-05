import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { beforeEach, describe, expect, it, vi } from "vitest";
import { LoginPage } from "./LoginPage";

vi.mock("../api", () => ({
  api: vi.fn(),
  errorMessage: (err: unknown) => (err instanceof Error ? err.message : "İstek başarısız"),
  saveToken: vi.fn(),
}));

import { api, saveToken } from "../api";

const apiMock = vi.mocked(api);
const saveTokenMock = vi.mocked(saveToken);

describe("LoginPage", () => {
  beforeEach(() => {
    apiMock.mockReset();
    saveTokenMock.mockReset();
  });

  it("logs in and hands the token to the app", async () => {
    const user = userEvent.setup();
    const onLoggedIn = vi.fn();
    apiMock.mockResolvedValue({
      status: 200,
      data: { tokenType: "Bearer", accessToken: "tok", expiresInSeconds: 60 },
    });

    render(<LoginPage onLoggedIn={onLoggedIn} />);
    await user.type(screen.getByLabelText("E-posta"), "owner@localhost");
    await user.type(screen.getByLabelText("Şifre"), "password");
    await user.click(screen.getByRole("button", { name: "Giriş" }));

    expect(saveTokenMock).toHaveBeenCalledWith("tok");
    expect(onLoggedIn).toHaveBeenCalledWith("tok");
    expect(apiMock).toHaveBeenCalledWith("/api/auth/login", {
      method: "POST",
      body: JSON.stringify({ email: "owner@localhost", password: "password" }),
    });
  });

  it("shows the API error and can switch to register", async () => {
    const user = userEvent.setup();
    apiMock.mockRejectedValue(new Error("listede yok"));
    render(<LoginPage onLoggedIn={vi.fn()} />);

    await user.type(screen.getByLabelText("E-posta"), "nope@localhost");
    await user.type(screen.getByLabelText("Şifre"), "password");
    await user.click(screen.getByRole("button", { name: "Giriş" }));
    expect(await screen.findByRole("alert")).toHaveProperty("textContent", "listede yok");

    await user.click(screen.getByRole("button", { name: "Kayıt ol" }));
    expect(screen.getByRole("heading", { name: "Kayıt" })).toBeTruthy();
    expect(screen.queryByRole("alert")).toBeNull();
  });
});
