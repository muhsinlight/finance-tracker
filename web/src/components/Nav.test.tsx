import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it, vi } from "vitest";
import { Nav } from "./Nav";

describe("Nav", () => {
  it("opens settings and leaves the page", async () => {
    const user = userEvent.setup();
    const onPage = vi.fn();
    const onLogout = vi.fn();
    render(<Nav page="payments" onPage={onPage} onLogout={onLogout} />);

    await user.click(screen.getByRole("button", { name: "Ayarlar" }));
    await user.click(screen.getByRole("button", { name: "Hesaplar" }));
    await user.click(screen.getByRole("button", { name: "Çıkış" }));

    expect(onPage).toHaveBeenCalledWith("accounts");
    expect(onLogout).toHaveBeenCalledOnce();
  });
});
