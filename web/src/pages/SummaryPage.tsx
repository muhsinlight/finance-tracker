import { useEffect, useState } from "react";
import { api, errorMessage } from "../api";
import { SpendBars } from "../components/SpendBars";
import { formatMoney, formatTryRate, kindLabel, monthLabel, tryToUsd, typeLabel } from "../format";
import { loadMonthPayments } from "../monthPayments";
import { monthByAccount, type AccountMonth } from "../spend";
import type { Account, Category, MonthlySummary, Payment, UsdRate } from "../types";
import { useUsdRate } from "../useUsdRate";

export function SummaryPage() {
  const [current, setCurrent] = useState<MonthlySummary | null>(null);
  const [saved, setSaved] = useState<MonthlySummary[]>([]);
  const [picked, setPicked] = useState<MonthlySummary | null>(null);
  const [accounts, setAccounts] = useState<Account[]>([]);
  const [categories, setCategories] = useState<Category[]>([]);
  const [monthPayments, setMonthPayments] = useState<Payment[]>([]);
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(true);
  const usd = useUsdRate();

  useEffect(() => {
    let active = true;
    Promise.all([
      api<MonthlySummary>("/api/monthly-summaries/current"),
      api<MonthlySummary[]>("/api/monthly-summaries"),
      api<Account[]>("/api/accounts"),
      api<Category[]>("/api/categories"),
    ])
      .then(([currentBody, savedBody, accountBody, categoryBody]) => {
        if (!active) {
          return;
        }
        setCurrent(currentBody.data);
        setSaved(savedBody.data || []);
        setAccounts(accountBody.data || []);
        setCategories(categoryBody.data || []);
      })
      .catch((err: unknown) => {
        if (active) {
          setError(errorMessage(err));
        }
      })
      .finally(() => {
        if (active) {
          setLoading(false);
        }
      });
    return () => {
      active = false;
    };
  }, []);

  const viewed = picked || current;

  useEffect(() => {
    if (!viewed) {
      return;
    }
    let active = true;
    loadMonthPayments(viewed.year, viewed.month)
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
  }, [viewed]);

  const byAccount = monthByAccount(monthPayments, categories);
  const banks = accounts.filter((item) => item.type === "BANK");
  const cash = accounts.filter((item) => item.type === "CASH");

  return (
    <section>
      <h1>Özet</h1>
      {usd.rate ? (
        <p className="muted">
          1 USD = {formatTryRate(usd.rate.tryPerUsd)} · TCMB {usd.rate.bulletinDate}. Aylık tutarlar TL olarak kayıtlıdır.
        </p>
      ) : null}
      {usd.error ? <p className="muted">{usd.error}</p> : null}
      {error ? <p className="error" role="alert">{error}</p> : null}
      {loading ? <p className="muted">Yükleniyor…</p> : null}
      {!loading && current && !picked ? (
        <SummaryCard
          title="Bu ay"
          summary={current}
          rate={usd.rate}
          banks={banks}
          cash={cash}
          byAccount={byAccount}
        />
      ) : null}
      <h2>Kayıtlı aylar</h2>
      {!loading && !error && saved.length === 0 ? <p className="muted">Henüz kapanmış ay yok.</p> : null}
      <ul className="list">
        {saved.map((summary) => (
          <li key={summary.year + "-" + summary.month}>
            <button
              type="button"
              className={
                picked && picked.year === summary.year && picked.month === summary.month
                  ? "card item button-card selected"
                  : "card item button-card"
              }
              onClick={() =>
                setPicked(
                  picked && picked.year === summary.year && picked.month === summary.month ? null : summary,
                )
              }
            >
              <span>{monthLabel(summary.year, summary.month)}</span>
              <span className={Number(summary.netAmount) < 0 ? "money expense" : "money income"}>
                {formatMoney(summary.netAmount)}
              </span>
            </button>
          </li>
        ))}
      </ul>
      {picked ? (
        <SummaryCard
          title={monthLabel(picked.year, picked.month)}
          summary={picked}
          rate={usd.rate}
          banks={banks}
          cash={cash}
          byAccount={byAccount}
        />
      ) : null}
    </section>
  );
}

function SummaryCard({
  title,
  summary,
  rate,
  banks,
  cash,
  byAccount,
}: {
  title: string;
  summary: MonthlySummary;
  rate: UsdRate | null;
  banks: Account[];
  cash: Account[];
  byAccount: Map<number, AccountMonth>;
}) {
  const lines = summary.lines || [];
  return (
    <article className="card summary">
      <h2>{title}</h2>
      <p>{monthLabel(summary.year, summary.month)}</p>
      <div className="totals">
        <div className="stat income">
          <span>Gelir</span>
          <strong className="money">{formatMoney(summary.totalIncome)}</strong>
          {rate ? <span className="muted">{tryToUsd(summary.totalIncome, rate.tryPerUsd)}</span> : null}
        </div>
        <div className="stat expense">
          <span>Gider</span>
          <strong className="money">{formatMoney(summary.totalExpense)}</strong>
          {rate ? <span className="muted">{tryToUsd(summary.totalExpense, rate.tryPerUsd)}</span> : null}
        </div>
        <div className="stat net">
          <span>Net</span>
          <strong className="money">{formatMoney(summary.netAmount)}</strong>
          {rate ? <span className="muted">{tryToUsd(summary.netAmount, rate.tryPerUsd)}</span> : null}
        </div>
      </div>
      {summary.emailedAt ? <p className="muted">Mail: {new Date(summary.emailedAt).toLocaleString("tr-TR")}</p> : null}
      {banks.length > 0 ? (
        <div className="account-break">
          <h3>Bankalar</h3>
          {banks.map((account) => (
            <AccountSpendRow key={account.id} account={account} month={byAccount.get(account.id)} />
          ))}
        </div>
      ) : null}
      {cash.length > 0 ? (
        <div className="account-break cash-break">
          <h3>Nakit</h3>
          {cash.map((account) => (
            <AccountSpendRow key={account.id} account={account} month={byAccount.get(account.id)} />
          ))}
        </div>
      ) : null}
      {lines.length === 0 ? <p className="muted">Bu ay satır yok.</p> : null}
      <ul className="lines">
        {lines.map((line) => (
          <li key={line.categoryId + "-" + line.kind}>
            <span>
              {line.categoryName} · {kindLabel(line.kind)}
            </span>
            <span className={line.kind === "INCOME" ? "money income" : "money expense"}>
              {formatMoney(line.totalAmount)}
            </span>
          </li>
        ))}
      </ul>
    </article>
  );
}

function AccountSpendRow({ account, month }: { account: Account; month: AccountMonth | undefined }) {
  const expense = month ? month.expense : "0.00";
  const top = month ? month.lines.slice(0, 3) : [];
  return (
    <div className={account.type === "CASH" ? "account-row cash" : "account-row bank"}>
      <div className="wallet-top">
        <div>
          <p className="item-title">{account.name}</p>
          <p className="muted">{typeLabel(account.type)}</p>
        </div>
        <div>
          <p className="muted">Bu ay çıkan</p>
          <p className="money expense">{formatMoney(expense)}</p>
        </div>
      </div>
      <SpendBars lines={top} empty="Bu hesaptan bu ay gider yok." />
    </div>
  );
}
