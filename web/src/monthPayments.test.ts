import { beforeEach, describe, expect, it, vi } from "vitest";
import type { Payment } from "./types";

vi.mock("./api", () => ({
  api: vi.fn(),
}));

import { api } from "./api";
import { loadMonthPayments } from "./monthPayments";

const apiMock = vi.mocked(api);

function payment(id: number): Payment {
  return {
    id,
    accountId: 1,
    categoryId: 2,
    amount: "10.00",
    direction: "EXPENSE",
    occurredOn: "2026-10-02",
    description: null,
    payUrl: null,
  };
}

describe("loadMonthPayments", () => {
  beforeEach(() => {
    apiMock.mockReset();
  });

  it("walks pages for the calendar month", async () => {
    apiMock
      .mockResolvedValueOnce({
        status: 200,
        data: { items: [payment(1)], page: 0, size: 100, totalElements: 2, totalPages: 2 },
      })
      .mockResolvedValueOnce({
        status: 200,
        data: { items: [payment(2)], page: 1, size: 100, totalElements: 2, totalPages: 2 },
      });

    const items = await loadMonthPayments(2026, 2);
    expect(items.map((item) => item.id)).toEqual([1, 2]);
    expect(apiMock).toHaveBeenCalledTimes(2);
    const first = String(apiMock.mock.calls[0]?.[0]);
    expect(first).toContain("from=2026-02-01");
    expect(first).toContain("to=2026-02-28");
    expect(first).toContain("page=0");
    expect(String(apiMock.mock.calls[1]?.[0])).toContain("page=1");
  });

  it("stops when the month has no pages", async () => {
    apiMock.mockResolvedValueOnce({
      status: 200,
      data: { items: [], page: 0, size: 100, totalElements: 0, totalPages: 0 },
    });

    const items = await loadMonthPayments(2026, 10);
    expect(items).toEqual([]);
    expect(apiMock).toHaveBeenCalledTimes(1);
  });
});
