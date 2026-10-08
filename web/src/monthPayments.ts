import { api } from "./api";
import { monthRange } from "./format";
import type { PageResponse, Payment } from "./types";

export async function loadMonthPayments(year: number, month: number): Promise<Payment[]> {
  const range = monthRange(year, month);
  const items: Payment[] = [];
  let page = 0;
  let totalPages = 1;
  while (page < totalPages) {
    const params = new URLSearchParams();
    params.set("from", range.from);
    params.set("to", range.to);
    params.set("page", String(page));
    params.set("size", "100");
    const body = await api<PageResponse<Payment>>("/api/payments?" + params.toString());
    const data = body.data;
    items.push(...(data.items || []));
    totalPages = data.totalPages || 0;
    page += 1;
    if (totalPages === 0) {
      break;
    }
  }
  return items;
}
