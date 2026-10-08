import { addMoney, moneyShare } from "./format";
import type { Category, Payment } from "./types";

export type SpendLine = {
  categoryId: number;
  categoryName: string;
  amount: string;
  percent: number;
};

export type AccountMonth = {
  accountId: number;
  income: string;
  expense: string;
  lines: SpendLine[];
};

export function monthByAccount(payments: Payment[], categories: Category[]): Map<number, AccountMonth> {
  const map = new Map<number, { income: string; expense: string; byCategory: Map<number, string> }>();
  for (const payment of payments) {
    let row = map.get(payment.accountId);
    if (!row) {
      row = { income: "0.00", expense: "0.00", byCategory: new Map() };
      map.set(payment.accountId, row);
    }
    if (payment.direction === "INCOME") {
      row.income = addMoney(row.income, payment.amount);
    } else {
      row.expense = addMoney(row.expense, payment.amount);
      row.byCategory.set(
        payment.categoryId,
        addMoney(row.byCategory.get(payment.categoryId) || "0.00", payment.amount),
      );
    }
  }
  const result = new Map<number, AccountMonth>();
  for (const [accountId, row] of map) {
    result.set(accountId, {
      accountId,
      income: row.income,
      expense: row.expense,
      lines: toLines(row.byCategory, row.expense, categories),
    });
  }
  return result;
}

export function expenseLines(payments: Payment[], categories: Category[]): SpendLine[] {
  const byCategory = new Map<number, string>();
  let expense = "0.00";
  for (const payment of payments) {
    if (payment.direction !== "EXPENSE") {
      continue;
    }
    expense = addMoney(expense, payment.amount);
    byCategory.set(payment.categoryId, addMoney(byCategory.get(payment.categoryId) || "0.00", payment.amount));
  }
  return toLines(byCategory, expense, categories);
}

function toLines(byCategory: Map<number, string>, expense: string, categories: Category[]): SpendLine[] {
  const lines: SpendLine[] = [];
  for (const [categoryId, amount] of byCategory) {
    const category = categories.find((item) => item.id === categoryId);
    lines.push({
      categoryId,
      categoryName: category ? category.name : "—",
      amount,
      percent: moneyShare(amount, expense),
    });
  }
  lines.sort((left, right) => right.percent - left.percent);
  return lines;
}
