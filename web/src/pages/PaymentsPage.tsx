import { useEffect, useState, type ChangeEvent } from "react";
import { api, errorMessage } from "../api";
import { SpendBars } from "../components/SpendBars";
import { formatMoney, kindLabel, monthLabel, monthRange, nameById } from "../format";
import { loadMonthPayments } from "../monthPayments";
import { expenseLines, monthByAccount, type AccountMonth } from "../spend";
import type { Account, Category, MonthlySummary, PageResponse, Payment, RecurringPayment } from "../types";
import { PaymentForm } from "./PaymentForm";

type PaymentFilters = {
  accountId: string;
  from: string;
  to: string;
  withPayUrl: boolean;
};

export function PaymentsPage() {
  const [accounts, setAccounts] = useState<Account[]>([]);
  const [categories, setCategories] = useState<Category[]>([]);
  const [summary, setSummary] = useState<MonthlySummary | null>(null);
  const [recurring, setRecurring] = useState<RecurringPayment[]>([]);
  const [monthPayments, setMonthPayments] = useState<Payment[]>([]);
  const [pageData, setPageData] = useState<PageResponse<Payment> | null>(null);
  const [listPage, setListPage] = useState(0);
  const [filters, setFilters] = useState<PaymentFilters>({ accountId: "", from: "", to: "", withPayUrl: false });
  const [editing, setEditing] = useState<Payment | null>(null);
  const [writing, setWriting] = useState(false);
  const [error, setError] = useState("");
  const [listsReady, setListsReady] = useState(false);
  const [listLoading, setListLoading] = useState(true);
  const [reload, setReload] = useState(0);
  const [formKey, setFormKey] = useState(0);

  const year = summary ? summary.year : new Date().getFullYear();
  const month = summary ? summary.month : new Date().getMonth() + 1;

  useEffect(() => {
    let active = true;
    Promise.all([
      api<Account[]>("/api/accounts"),
      api<Category[]>("/api/categories"),
      api<MonthlySummary>("/api/monthly-summaries/current"),
      api<RecurringPayment[]>("/api/payments/recurring"),
    ])
      .then(([accountBody, categoryBody, summaryBody, recurringBody]) => {
        if (!active) {
          return;
        }
        setAccounts(accountBody.data || []);
        setCategories(categoryBody.data || []);
        setSummary(summaryBody.data);
        setRecurring(recurringBody.data || []);
      })
      .catch((err: unknown) => {
        if (active) {
          setError(errorMessage(err));
        }
      })
      .finally(() => {
        if (active) {
          setListsReady(true);
        }
      });
    return () => {
      active = false;
    };
  }, [reload]);

  useEffect(() => {
    if (!summary) {
      return;
    }
    let active = true;
    loadMonthPayments(summary.year, summary.month)
      .then((items) => {
        if (active) {
          setMonthPayments(items);
        }
      })
      .catch((err: unknown) => {
        if (active) {
          setError(errorMessage(err));
        }
      });
    return () => {
      active = false;
    };
  }, [summary, reload]);

  useEffect(() => {
    let active = true;
    setListLoading(true);
    const params = new URLSearchParams();
    params.set("page", String(listPage));
    params.set("size", "20");
    if (filters.accountId) {
      params.set("accountId", filters.accountId);
    }
    if (filters.from) {
      params.set("from", filters.from);
    }
    if (filters.to) {
      params.set("to", filters.to);
    }
    if (filters.withPayUrl) {
      params.set("withPayUrl", "true");
    }
    api<PageResponse<Payment>>("/api/payments?" + params.toString())
      .then((body) => {
        if (active) {
          setPageData(body.data);
          setError("");
        }
      })
      .catch((err: unknown) => {
        if (active) {
          setError(errorMessage(err));
        }
      })
      .finally(() => {
        if (active) {
          setListLoading(false);
        }
      });
    return () => {
      active = false;
    };
  }, [listPage, filters, reload]);

  function changeFilter(event: ChangeEvent<HTMLInputElement | HTMLSelectElement>) {
    const target = event.target;
    setListPage(0);
    if (target instanceof HTMLInputElement && target.type === "checkbox") {
      setFilters((current) => ({ ...current, withPayUrl: target.checked }));
      return;
    }
    const name = target.name as "from" | "to";
    setFilters((current) => ({ ...current, [name]: target.value }));
  }

  function pickAccount(accountId: number) {
    const range = monthRange(year, month);
    setListPage(0);
    setFilters((current) => {
      if (current.accountId === String(accountId)) {
        return { ...current, accountId: "", from: "", to: "" };
      }
      return { ...current, accountId: String(accountId), from: range.from, to: range.to };
    });
  }

  async function remove(payment: Payment) {
    if (!window.confirm("Bu ödeme silinsin mi?")) {
      return;
    }
    setError("");
    try {
      await api<string>("/api/payments/" + payment.id, { method: "DELETE" });
      if (editing && editing.id === payment.id) {
        setEditing(null);
      }
      setReload((value) => value + 1);
    } catch (err) {
      setError(errorMessage(err));
    }
  }

  const items = pageData ? pageData.items : [];
  const due = recurring
    .filter((item) => item.active && !(item.lastAppliedYear === year && item.lastAppliedMonth === month))
    .slice()
    .sort((a, b) => a.dayOfMonth - b.dayOfMonth);
  const formOpen = writing || editing !== null;
  const byAccount = monthByAccount(monthPayments, categories);
  const selectedId = filters.accountId ? Number(filters.accountId) : 0;
  const selectedMonth = selectedId ? byAccount.get(selectedId) : undefined;
  const barPayments = selectedId
    ? monthPayments.filter((item) => item.accountId === selectedId)
    : monthPayments;
  const bars = expenseLines(barPayments, categories);
  const banks = accounts.filter((item) => item.type === "BANK");
  const cash = accounts.filter((item) => item.type === "CASH");

  return (
    <section>
      <div className="track-head">
        <h1>Takip</h1>
        {listsReady && !formOpen ? (
          <button type="button" onClick={() => setWriting(true)}>
            Ödeme yaz
          </button>
        ) : null}
      </div>
      {error ? (
        <p className="error" role="alert">
          {error}
        </p>
      ) : null}
      {!listsReady ? <p className="muted">Yükleniyor…</p> : null}
      {listsReady && accounts.length === 0 ? (
        <p className="muted">Önce Ayarlar içinden hesap aç, sonra buradan yaz.</p>
      ) : null}
      {banks.length > 0 ? (
        <div className="wallets">
          {banks.map((account) => (
            <WalletCard
              key={account.id}
              account={account}
              month={byAccount.get(account.id)}
              due={due.filter((item) => item.accountId === account.id)}
              categories={categories}
              selected={filters.accountId === String(account.id)}
              onPick={pickAccount}
            />
          ))}
        </div>
      ) : null}
      {cash.length > 0 ? (
        <div className="wallets cash-wallets">
          {cash.map((account) => (
            <WalletCard
              key={account.id}
              account={account}
              month={byAccount.get(account.id)}
              due={due.filter((item) => item.accountId === account.id)}
              categories={categories}
              selected={filters.accountId === String(account.id)}
              onPick={pickAccount}
            />
          ))}
        </div>
      ) : null}
      {selectedMonth ? (
        <div className="totals">
          <div className="stat income">
            <span>{monthLabel(year, month)} giren</span>
            <strong className="money">{formatMoney(selectedMonth.income)}</strong>
          </div>
          <div className="stat expense">
            <span>Çıkan</span>
            <strong className="money">{formatMoney(selectedMonth.expense)}</strong>
          </div>
          <div className="stat net">
            <span>Kalan</span>
            <strong className="money">
              {formatMoney(accounts.find((item) => item.id === selectedId)?.balance || "0.00")}
            </strong>
          </div>
        </div>
      ) : summary ? (
        <div className="totals">
          <div className="stat income">
            <span>{monthLabel(summary.year, summary.month)} gelir</span>
            <strong className="money">{formatMoney(summary.totalIncome)}</strong>
          </div>
          <div className="stat expense">
            <span>Gider</span>
            <strong className="money">{formatMoney(summary.totalExpense)}</strong>
          </div>
          <div className="stat net">
            <span>Net</span>
            <strong className="money">{formatMoney(summary.netAmount)}</strong>
          </div>
        </div>
      ) : null}
      {listsReady ? (
        <article className="card spend">
          <h2>
            {selectedId
              ? nameById(accounts, selectedId) + " · " + monthLabel(year, month)
              : monthLabel(year, month) + " nereye gitti"}
          </h2>
          <SpendBars lines={bars} empty="Bu ay gider yok." />
        </article>
      ) : null}
      {formOpen ? (
        <PaymentForm
          key={editing ? "edit-" + editing.id : "new-" + formKey}
          accounts={accounts}
          categories={categories}
          editing={editing}
          preferredAccountId={filters.accountId}
          onSaved={() => {
            setEditing(null);
            setWriting(false);
            setFormKey((value) => value + 1);
            setReload((value) => value + 1);
          }}
          onCancel={() => {
            setEditing(null);
            setWriting(false);
          }}
        />
      ) : null}
      <form className="card filters" onSubmit={(event) => event.preventDefault()}>
        <div className="field">
          <label htmlFor="filter-from">Başlangıç</label>
          <input id="filter-from" name="from" type="date" value={filters.from} onChange={changeFilter} />
        </div>
        <div className="field">
          <label htmlFor="filter-to">Bitiş</label>
          <input id="filter-to" name="to" type="date" value={filters.to} onChange={changeFilter} />
        </div>
        <label className="check" htmlFor="filter-url">
          <input
            id="filter-url"
            name="withPayUrl"
            type="checkbox"
            checked={filters.withPayUrl}
            onChange={changeFilter}
          />
          Yalnızca linki olanlar
        </label>
      </form>
      {listLoading && !pageData ? <p className="muted">Yükleniyor…</p> : null}
      {!listLoading && !error && items.length === 0 ? <p className="muted">Ödeme yok. Ödeme yaz ile ekle.</p> : null}
      <ul className="list">
        {items.map((payment) => (
          <li
            key={payment.id}
            className={payment.direction === "INCOME" ? "card item income-card" : "card item expense-card"}
          >
            <div>
              <p className="item-title">
                {payment.occurredOn}
                <span className={payment.direction === "INCOME" ? "tag income" : "tag expense"}>
                  {kindLabel(payment.direction)}
                </span>
              </p>
              <p>
                {nameById(categories, payment.categoryId)} · {nameById(accounts, payment.accountId)}
              </p>
              {payment.description ? <p className="muted">{payment.description}</p> : null}
            </div>
            <p className={payment.direction === "INCOME" ? "money income" : "money expense"}>
              {payment.direction === "EXPENSE" ? "−" : ""}
              {formatMoney(payment.amount)}
            </p>
            <div className="actions">
              {payment.payUrl ? (
                <a href={payment.payUrl} target="_blank" rel="noreferrer">
                  Öde
                </a>
              ) : null}
              <button
                type="button"
                className="secondary"
                onClick={() => {
                  setWriting(false);
                  setEditing(payment);
                }}
              >
                Düzelt
              </button>
              <button type="button" className="danger" onClick={() => remove(payment)}>
                Sil
              </button>
            </div>
          </li>
        ))}
      </ul>
      {pageData && pageData.totalPages > 1 ? (
        <div className="pager">
          <button type="button" disabled={listPage === 0} onClick={() => setListPage(listPage - 1)}>
            Önceki
          </button>
          <span>
            {listPage + 1} / {pageData.totalPages}
          </span>
          <button
            type="button"
            disabled={listPage + 1 >= pageData.totalPages}
            onClick={() => setListPage(listPage + 1)}
          >
            Sonraki
          </button>
        </div>
      ) : null}
    </section>
  );
}

function WalletCard({
  account,
  month,
  due,
  categories,
  selected,
  onPick,
}: {
  account: Account;
  month: AccountMonth | undefined;
  due: RecurringPayment[];
  categories: Category[];
  selected: boolean;
  onPick: (accountId: number) => void;
}) {
  const income = month ? month.income : "0.00";
  const expense = month ? month.expense : "0.00";
  const kind = account.type === "CASH" ? "cash" : "bank";
  return (
    <article className={selected ? "card wallet " + kind + " selected" : "card wallet " + kind}>
      <button type="button" className="wallet-hit" onClick={() => onPick(account.id)}>
        <div className="wallet-top">
          <div>
            <p className="item-title">{account.name}</p>
            <p className="muted">{account.type === "CASH" ? "Nakit" : "Banka"}</p>
          </div>
          <div className="wallet-remain">
            <p className="muted">Kalan</p>
            <p className="money">{formatMoney(account.balance)}</p>
          </div>
        </div>
        <p className="wallet-flow">
          <span className="money income">+{formatMoney(income)}</span>
          <span className="money expense">−{formatMoney(expense)}</span>
        </p>
      </button>
      {due.length > 0 ? (
        <ul className="due-list">
          {due.map((item) => (
            <li key={item.id}>
              <span>
                {item.dayOfMonth + ". gün · " + nameById(categories, item.categoryId)}
              </span>
              <span className={item.direction === "INCOME" ? "money income" : "money expense"}>
                {formatMoney(item.amount)}
              </span>
            </li>
          ))}
        </ul>
      ) : null}
    </article>
  );
}
