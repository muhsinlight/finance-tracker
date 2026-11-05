import { describe, expect, it } from "vitest";
import { expenseLines, monthByAccount } from "./spend";
import type { Category, Payment } from "./types";

const categories: Category[] = [
  { id: 1, name: "Maaş", kind: "INCOME", payUrl: null },
  { id: 2, name: "Market", kind: "EXPENSE", payUrl: null },
  { id: 3, name: "Kira", kind: "EXPENSE", payUrl: "https://pay.example" },
];

function payment(partial: Partial<Payment> & Pick<Payment, "id" | "accountId" | "categoryId" | "amount" | "direction">): Payment {
  return {
    occurredOn: "2026-10-01",
    description: null,
    payUrl: null,
    ...partial,
  };
}

describe("spend", () => {
  const payments = [
    payment({ id: 1, accountId: 7, categoryId: 1, amount: "1000.00", direction: "INCOME" }),
    payment({ id: 2, accountId: 7, categoryId: 2, amount: "100.00", direction: "EXPENSE" }),
    payment({ id: 3, accountId: 7, categoryId: 3, amount: "300.00", direction: "EXPENSE" }),
    payment({ id: 4, accountId: 8, categoryId: 2, amount: "40.00", direction: "EXPENSE" }),
    payment({ id: 5, accountId: 7, categoryId: 99, amount: "100.00", direction: "EXPENSE" }),
  ];

  it("splits a month by account and sorts expense lines", () => {
    const byAccount = monthByAccount(payments, categories);
    const cash = byAccount.get(7);
    expect(cash?.income).toBe("1000.00");
    expect(cash?.expense).toBe("500.00");
    expect(cash?.lines.map((line) => line.categoryName)).toEqual(["Kira", "Market", "—"]);
    expect(cash?.lines[0]?.percent).toBe(60);
    expect(cash?.lines[1]?.percent).toBe(20);
    expect(byAccount.get(8)?.income).toBe("0.00");
    expect(byAccount.get(8)?.expense).toBe("40.00");
  });

  it("ignores income when building expense lines", () => {
    const lines = expenseLines(payments, categories);
    expect(lines.map((line) => line.amount)).toEqual(["300.00", "140.00", "100.00"]);
    expect(lines[0]?.percent).toBe(56);
  });
});
