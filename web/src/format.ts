import type { AccountType, CategoryKind } from "./types";

const months = [
  "Ocak",
  "Şubat",
  "Mart",
  "Nisan",
  "Mayıs",
  "Haziran",
  "Temmuz",
  "Ağustos",
  "Eylül",
  "Ekim",
  "Kasım",
  "Aralık",
];

export function formatTryRate(amount: string): string {
  if (!/^\d+(\.\d+)?$/.test(amount)) {
    return "—";
  }
  return new Intl.NumberFormat("tr-TR", {
    minimumFractionDigits: 4,
    maximumFractionDigits: 4,
  }).format(Number(amount)) + " TL";
}

export function tryToUsd(tryAmount: string, tryPerUsd: string): string | null {
  const amount = parseDecimal(tryAmount);
  const rate = parseDecimal(tryPerUsd);
  if (!amount || !rate || rate.negative || rate.minor === 0n) {
    return null;
  }
  const amountCents = toScale(amount.minor, amount.scale, 2);
  const numerator = amountCents * 10n ** BigInt(rate.scale);
  const quotient = numerator / rate.minor;
  const remainder = numerator % rate.minor;
  let usdCents = quotient;
  if (remainder * 2n >= rate.minor) {
    usdCents += 1n;
  }
  const whole = usdCents / 100n;
  const fraction = (usdCents % 100n).toString().padStart(2, "0");
  const signed = (amount.negative ? "-" : "") + whole.toString() + "." + fraction;
  return new Intl.NumberFormat("tr-TR", {
    style: "currency",
    currency: "USD",
  }).format(Number(signed));
}

function parseDecimal(value: string): { negative: boolean; minor: bigint; scale: number } | null {
  const match = /^(-?)(\d+)(?:\.(\d+))?$/.exec(value);
  if (!match) {
    return null;
  }
  const fraction = match[3] || "";
  return {
    negative: match[1] === "-",
    minor: BigInt(match[2] + fraction),
    scale: fraction.length,
  };
}

function toScale(minor: bigint, scale: number, target: number): bigint {
  if (scale === target) {
    return minor;
  }
  if (scale < target) {
    return minor * 10n ** BigInt(target - scale);
  }
  const divisor = 10n ** BigInt(scale - target);
  const quotient = minor / divisor;
  const remainder = minor % divisor;
  if (remainder * 2n >= divisor) {
    return quotient + 1n;
  }
  return quotient;
}

export function formatMoney(amount: string): string {
  if (!/^-?\d+(\.\d+)?$/.test(amount)) {
    return "—";
  }
  return new Intl.NumberFormat("tr-TR", {
    style: "currency",
    currency: "TRY",
  }).format(Number(amount));
}

export function kindLabel(kind: CategoryKind): string {
  if (kind === "INCOME") {
    return "Gelir";
  }
  return "Gider";
}

export function typeLabel(type: AccountType): string {
  if (type === "CASH") {
    return "Nakit";
  }
  return "Banka";
}

export function monthLabel(year: number, month: number): string {
  const name = months[month - 1] || String(month);
  return name + " " + year;
}

export function nameById(list: { id: number; name: string }[], id: number): string {
  const found = list.find((item) => item.id === id);
  return found ? found.name : "—";
}

export function todayIso(): string {
  const now = new Date();
  const month = String(now.getMonth() + 1).padStart(2, "0");
  const day = String(now.getDate()).padStart(2, "0");
  return now.getFullYear() + "-" + month + "-" + day;
}

export function blankToNull(value: string): string | null {
  const text = value.trim();
  return text ? text : null;
}

export function monthRange(year: number, month: number): { from: string; to: string } {
  const lastDay = new Date(year, month, 0).getDate();
  const mm = String(month).padStart(2, "0");
  return {
    from: year + "-" + mm + "-01",
    to: year + "-" + mm + "-" + String(lastDay).padStart(2, "0"),
  };
}

export function addMoney(left: string, right: string): string {
  return fromCents(toCents(left) + toCents(right));
}

export function moneyShare(part: string, whole: string): number {
  const total = toCents(whole);
  if (total <= 0n) {
    return 0;
  }
  const share = toCents(part);
  if (share <= 0n) {
    return 0;
  }
  return Number((share * 100n + total / 2n) / total);
}

function toCents(value: string): bigint {
  const parsed = parseDecimal(value);
  if (!parsed) {
    return 0n;
  }
  const scaled = toScale(parsed.minor, parsed.scale, 2);
  return parsed.negative ? -scaled : scaled;
}

function fromCents(cents: bigint): string {
  const negative = cents < 0n;
  const abs = negative ? -cents : cents;
  const whole = abs / 100n;
  const fraction = (abs % 100n).toString().padStart(2, "0");
  return (negative ? "-" : "") + whole.toString() + "." + fraction;
}

export function parseTryAmount(raw: string): string | null {
  const text = raw.trim().replace(/\s/g, "");
  if (!text) {
    return null;
  }
  let normalized = text;
  if (text.includes(",")) {
    if (!/^(?:\d+|\d{1,3}(?:\.\d{3})+),\d{1,2}$/.test(text)) {
      return null;
    }
    normalized = text.replace(/\./g, "").replace(",", ".");
  } else if (/^\d{1,3}(\.\d{3})+$/.test(text)) {
    normalized = text.replace(/\./g, "");
  }
  if (!/^\d+(\.\d{1,2})?$/.test(normalized)) {
    return null;
  }
  return normalized;
}

export function normalizeAmount(raw: string): string | null {
  const text = parseTryAmount(raw);
  if (!text || toCents(text) <= 0n) {
    return null;
  }
  return text;
}

export function normalizeOpeningAmount(raw: string): string | null {
  const text = raw.trim();
  if (!text) {
    return "0.00";
  }
  const parsed = parseTryAmount(raw);
  if (!parsed) {
    return null;
  }
  return parsed;
}
