export type CategoryKind = "INCOME" | "EXPENSE";
export type AccountType = "CASH" | "BANK";
export type CurrencyCode = "TRY";
export type PageId = "payments" | "summary" | "accounts" | "categories" | "recurring" | "password";

export type ApiResponse<T> = {
  status: number;
  message?: string;
  data: T;
};

export type PageResponse<T> = {
  items: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
};

export type AuthToken = {
  tokenType: string;
  accessToken: string;
  expiresInSeconds: number;
};

export type LoginRequest = {
  email: string;
  password: string;
};

export type ChangePasswordRequest = {
  code: string;
  newPassword: string;
};

export type UsdRate = {
  tryPerUsd: string;
  bulletinDate: string;
  source: string;
};

export type Account = {
  id: number;
  name: string;
  type: AccountType;
  currency: CurrencyCode;
  openingBalance: string;
  balance: string;
};

export type AccountWrite = {
  name: string;
  type: AccountType;
  openingBalance: string;
};

export type Category = {
  id: number;
  name: string;
  kind: CategoryKind;
  payUrl: string | null;
};

export type CategoryWrite = {
  name: string;
  kind: CategoryKind;
  payUrl: string | null;
};

export type ReceiptRead = {
  merchant: string | null;
  occurredOn: string | null;
  amount: string | null;
  text: string;
};

export type Payment = {
  id: number;
  accountId: number;
  categoryId: number;
  amount: string;
  direction: CategoryKind;
  occurredOn: string;
  description: string | null;
  payUrl: string | null;
};

export type PaymentWrite = {
  accountId: number;
  categoryId: number;
  amount: string;
  direction: CategoryKind;
  occurredOn: string;
  description: string | null;
  payUrl: string | null;
};

export type RecurringPayment = {
  id: number;
  accountId: number;
  categoryId: number;
  amount: string;
  direction: CategoryKind;
  dayOfMonth: number;
  description: string | null;
  payUrl: string | null;
  active: boolean;
  lastAppliedYear: number | null;
  lastAppliedMonth: number | null;
};

export type RecurringWrite = {
  accountId: number;
  categoryId: number;
  amount: string;
  direction: CategoryKind;
  dayOfMonth: number;
  description: string | null;
  payUrl: string | null;
};

export type RecurringUpdate = RecurringWrite & {
  active: boolean;
};

export type MonthlySummaryLine = {
  categoryId: number;
  categoryName: string;
  kind: CategoryKind;
  totalAmount: string;
};

export type MonthlySummary = {
  year: number;
  month: number;
  totalIncome: string;
  totalExpense: string;
  netAmount: string;
  emailedAt: string | null;
  lines: MonthlySummaryLine[] | null;
};
