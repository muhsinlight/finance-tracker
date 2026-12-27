import { describe, expect, it } from "vitest";
import {
  addMoney,
  blankToNull,
  formatMoney,
  formatTryRate,
  kindLabel,
  moneyShare,
  monthLabel,
  monthRange,
  nameById,
  normalizeAmount,
  normalizeOpeningAmount,
  parseTryAmount,
  tryToUsd,
  typeLabel,
} from "./format";

describe("format", () => {
  it("adds money at cent scale", () => {
    expect(addMoney("1.50", "2.50")).toBe("4.00");
    expect(addMoney("0.01", "0.02")).toBe("0.03");
    expect(addMoney("-1.00", "0.40")).toBe("-0.60");
  });

  it("shares a part of the whole in whole percent", () => {
    expect(moneyShare("1.00", "4.00")).toBe(25);
    expect(moneyShare("1.00", "3.00")).toBe(33);
    expect(moneyShare("0", "10.00")).toBe(0);
    expect(moneyShare("1.00", "0")).toBe(0);
  });

  it("builds a calendar month range", () => {
    expect(monthRange(2026, 2)).toEqual({ from: "2026-02-01", to: "2026-02-28" });
    expect(monthRange(2024, 2)).toEqual({ from: "2024-02-01", to: "2024-02-29" });
    expect(monthRange(2026, 10)).toEqual({ from: "2026-10-01", to: "2026-10-31" });
  });

  it("parses Turkish amounts", () => {
    expect(parseTryAmount("1.234,50")).toBe("1234.50");
    expect(parseTryAmount("1.234")).toBe("1234");
    expect(parseTryAmount("12,5")).toBe("12.5");
    expect(parseTryAmount("10.50")).toBe("10.50");
    expect(parseTryAmount("")).toBeNull();
    expect(parseTryAmount("abc")).toBeNull();
    expect(parseTryAmount("1.234,567")).toBeNull();
    expect(parseTryAmount("12.34,50")).toBeNull();
    expect(parseTryAmount("1,2.3")).toBeNull();
    expect(parseTryAmount("1.234.567,89")).toBe("1234567.89");
    expect(parseTryAmount("1234,50")).toBe("1234.50");
  });

  it("rejects a zero payment and keeps a blank opening balance", () => {
    expect(normalizeAmount("0")).toBeNull();
    expect(normalizeAmount("  ")).toBeNull();
    expect(normalizeAmount("15")).toBe("15");
    expect(normalizeOpeningAmount("")).toBe("0.00");
    expect(normalizeOpeningAmount("10")).toBe("10");
    expect(normalizeOpeningAmount("x")).toBeNull();
  });

  it("labels kinds, types, months and names", () => {
    expect(kindLabel("INCOME")).toBe("Gelir");
    expect(kindLabel("EXPENSE")).toBe("Gider");
    expect(typeLabel("CASH")).toBe("Nakit");
    expect(typeLabel("BANK")).toBe("Banka");
    expect(monthLabel(2026, 10)).toBe("Ekim 2026");
    expect(monthLabel(2026, 13)).toBe("13 2026");
    expect(nameById([{ id: 2, name: "Kira" }], 2)).toBe("Kira");
    expect(nameById([{ id: 2, name: "Kira" }], 9)).toBe("—");
    expect(blankToNull("  ")).toBeNull();
    expect(blankToNull(" not ")).toBe("not");
  });

  it("rejects bad money text and rounds dollars half up", () => {
    expect(formatMoney("nope")).toBe("—");
    expect(formatTryRate("nope")).toBe("—");
    expect(formatMoney("10.50")).toMatch(/10,50/);
    expect(tryToUsd("0", "40")).toMatch(/0,00/);
    expect(tryToUsd("100", "0")).toBeNull();
    expect(tryToUsd("100", "-40")).toBeNull();
    expect(tryToUsd("-100", "40")).toMatch(/-.*2,50/);
    expect(tryToUsd("1.00", "3.00")).toMatch(/0,33/);
    expect(tryToUsd("100.00", "40.00")).toMatch(/2,50/);
  });
});
