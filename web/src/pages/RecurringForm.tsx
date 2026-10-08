import { useEffect, useState, type ChangeEvent, type FormEvent } from "react";
import { api, errorMessage } from "../api";
import { blankToNull, kindLabel, normalizeAmount } from "../format";
import type { Account, Category, RecurringPayment, RecurringUpdate, RecurringWrite } from "../types";

type RecurringFormState = {
  accountId: string;
  categoryId: string;
  amount: string;
  dayOfMonth: string;
  description: string;
  payUrl: string;
  active: boolean;
};

const emptyForm: RecurringFormState = {
  accountId: "",
  categoryId: "",
  amount: "",
  dayOfMonth: "1",
  description: "",
  payUrl: "",
  active: true,
};

type RecurringFormProps = {
  accounts: Account[];
  categories: Category[];
  editing: RecurringPayment | null;
  onSaved: () => void;
  onCancel: () => void;
};

export function RecurringForm({ accounts, categories, editing, onSaved, onCancel }: RecurringFormProps) {
  const [form, setForm] = useState<RecurringFormState>(emptyForm);
  const [error, setError] = useState("");
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    if (!editing) {
      setForm(emptyForm);
      setError("");
      return;
    }
    setForm({
      accountId: String(editing.accountId),
      categoryId: String(editing.categoryId),
      amount: editing.amount,
      dayOfMonth: String(editing.dayOfMonth),
      description: editing.description || "",
      payUrl: editing.payUrl || "",
      active: editing.active,
    });
    setError("");
  }, [editing]);

  function change(event: ChangeEvent<HTMLInputElement | HTMLSelectElement>) {
    const target = event.target;
    if (target instanceof HTMLInputElement && target.type === "checkbox") {
      setForm((current) => ({ ...current, active: target.checked }));
      return;
    }
    const name = target.name as "accountId" | "categoryId" | "amount" | "dayOfMonth" | "description" | "payUrl";
    setForm((current) => ({ ...current, [name]: target.value }));
  }

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const category = categories.find((item) => String(item.id) === form.categoryId);
    const amount = normalizeAmount(form.amount);
    const day = Number(form.dayOfMonth);
    if (!form.accountId || !category || !amount || day < 1 || day > 31) {
      setError("Hesap, kategori, tutar ve ayın günü (1-31) gerekli. Tutar 10.300,50 olabilir.");
      return;
    }
    const payload: RecurringWrite = {
      accountId: Number(form.accountId),
      categoryId: category.id,
      amount,
      direction: category.kind,
      dayOfMonth: day,
      description: blankToNull(form.description),
      payUrl: blankToNull(form.payUrl),
    };
    setSaving(true);
    setError("");
    try {
      if (editing) {
        const update: RecurringUpdate = { ...payload, active: form.active };
        await api<RecurringPayment>("/api/payments/recurring/" + editing.id, {
          method: "PUT",
          body: JSON.stringify(update),
        });
      } else {
        await api<RecurringPayment>("/api/payments/recurring", {
          method: "POST",
          body: JSON.stringify(payload),
        });
      }
      onSaved();
    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setSaving(false);
    }
  }

  if (accounts.length === 0 || categories.length === 0) {
    return <p className="muted">Şablon için önce hesap ve kategori oluştur.</p>;
  }

  const selected = categories.find((item) => String(item.id) === form.categoryId);

  return (
    <form className="card form" onSubmit={submit}>
      <h2>{editing ? "Şablonu düzelt" : "Yeni şablon"}</h2>
      <div className="fields">
        <div className="field">
          <label htmlFor="rec-amount">Tutar (TRY)</label>
          <input id="rec-amount" name="amount" inputMode="decimal" value={form.amount} onChange={change} required />
        </div>
        <div className="field">
          <label htmlFor="rec-account">Hesap</label>
          <select id="rec-account" name="accountId" value={form.accountId} onChange={change} required>
            <option value="">Seç</option>
            {accounts.map((account) => (
              <option key={account.id} value={account.id}>
                {account.name}
              </option>
            ))}
          </select>
        </div>
        <div className="field">
          <label htmlFor="rec-category">Kategori</label>
          <select id="rec-category" name="categoryId" value={form.categoryId} onChange={change} required>
            <option value="">Seç</option>
            {categories.map((category) => (
              <option key={category.id} value={category.id}>
                {category.name} · {kindLabel(category.kind)}
              </option>
            ))}
          </select>
        </div>
        <p className="muted span-2">
          {selected ? "Yön: " + kindLabel(selected.kind) : "Yön, kategorinin türünden gelir."}
        </p>
        <div className="field">
          <label htmlFor="rec-day">Ayın günü</label>
          <input
            id="rec-day"
            name="dayOfMonth"
            type="number"
            min="1"
            max="31"
            value={form.dayOfMonth}
            onChange={change}
            required
          />
        </div>
        <div className="field">
          <label htmlFor="rec-description">Açıklama</label>
          <input id="rec-description" name="description" maxLength={255} value={form.description} onChange={change} />
        </div>
        <div className="field">
          <label htmlFor="rec-url">Ödeme linki</label>
          <input id="rec-url" name="payUrl" type="url" value={form.payUrl} onChange={change} placeholder="https://" />
        </div>
        {editing ? (
          <label className="check span-2" htmlFor="rec-active">
            <input id="rec-active" name="active" type="checkbox" checked={form.active} onChange={change} />
            Aktif
          </label>
        ) : null}
      </div>
      {error ? <p className="error" role="alert">{error}</p> : null}
      <div className="actions">
        <button type="submit" disabled={saving}>
          {saving ? "Kaydediliyor…" : editing ? "Güncelle" : "Ekle"}
        </button>
        <button type="button" className="secondary" onClick={onCancel}>
          Vazgeç
        </button>
      </div>
    </form>
  );
}
