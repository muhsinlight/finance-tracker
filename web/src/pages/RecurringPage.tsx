import { useEffect, useState } from "react";
import { api, errorMessage } from "../api";
import { formatMoney, nameById } from "../format";
import type { Account, Category, RecurringPayment } from "../types";
import { RecurringForm } from "./RecurringForm";

export function RecurringPage() {
  const [accounts, setAccounts] = useState<Account[]>([]);
  const [categories, setCategories] = useState<Category[]>([]);
  const [items, setItems] = useState<RecurringPayment[]>([]);
  const [editing, setEditing] = useState<RecurringPayment | null>(null);
  const [writing, setWriting] = useState(false);
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(true);
  const [reload, setReload] = useState(0);
  const [formKey, setFormKey] = useState(0);
  const formOpen = writing || editing !== null;

  useEffect(() => {
    let active = true;
    Promise.all([
      api<Account[]>("/api/accounts"),
      api<Category[]>("/api/categories"),
      api<RecurringPayment[]>("/api/payments/recurring"),
    ])
      .then(([accountBody, categoryBody, recurringBody]) => {
        if (!active) {
          return;
        }
        setAccounts(accountBody.data || []);
        setCategories(categoryBody.data || []);
        setItems(recurringBody.data || []);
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
  }, [reload]);

  async function remove(item: RecurringPayment) {
    if (!window.confirm("Şablon silinsin mi? Yazılmış ödemeler kalır.")) {
      return;
    }
    setError("");
    try {
      await api<string>("/api/payments/recurring/" + item.id, { method: "DELETE" });
      if (editing && editing.id === item.id) {
        setEditing(null);
      }
      setReload((value) => value + 1);
    } catch (err) {
      setError(errorMessage(err));
    }
  }

  return (
    <section>
      <div className="track-head">
        <h1>Tekrarlayan ödemeler</h1>
        {!loading && !formOpen ? (
          <button type="button" onClick={() => setWriting(true)}>
            Şablon ekle
          </button>
        ) : null}
      </div>
      {error ? <p className="error" role="alert">{error}</p> : null}
      {loading ? <p className="muted">Yükleniyor…</p> : null}
      {formOpen ? (
        <RecurringForm
          key={editing ? "edit-" + editing.id : "new-" + formKey}
          accounts={accounts}
          categories={categories}
          editing={editing}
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
      {!loading && !error && items.length === 0 ? <p className="muted">Şablon yok. Şablon ekle ile aç.</p> : null}
      <ul className="list">
        {items.map((item) => (
          <li
            key={item.id}
            className={item.direction === "INCOME" ? "card item income-card" : "card item expense-card"}
          >
            <div>
              <p className="item-title">Her ayın {item.dayOfMonth}. günü</p>
              <p>
                {nameById(categories, item.categoryId)} · {nameById(accounts, item.accountId)}
              </p>
              <p className="muted">{item.active ? "Aktif" : "Durduruldu"}</p>
              {item.description ? <p className="muted">{item.description}</p> : null}
            </div>
            <p className={item.direction === "INCOME" ? "money income" : "money expense"}>
              {formatMoney(item.amount)}
            </p>
            <div className="actions">
              <button
                type="button"
                className="secondary"
                onClick={() => {
                  setWriting(false);
                  setEditing(item);
                }}
              >
                Düzelt
              </button>
              <button type="button" className="danger" onClick={() => remove(item)}>
                Sil
              </button>
            </div>
          </li>
        ))}
      </ul>
    </section>
  );
}
