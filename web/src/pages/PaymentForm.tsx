import { useEffect, useState, type ChangeEvent, type FormEvent } from "react";
import { api, apiForm, errorMessage } from "../api";
import { blankToNull, kindLabel, normalizeAmount, todayIso } from "../format";
import type { Account, Category, Payment, PaymentWrite, ReceiptRead } from "../types";

const LAST_ACCOUNT = "finance-last-account";
const LAST_CATEGORY = "finance-last-category";

type PaymentFormState = {
  accountId: string;
  categoryId: string;
  amount: string;
  occurredOn: string;
  description: string;
  payUrl: string;
};

type PaymentFormProps = {
  accounts: Account[];
  categories: Category[];
  editing: Payment | null;
  preferredAccountId: string;
  onSaved: () => void;
  onCancel: () => void;
};

function readStored(key: string): string {
  try {
    return localStorage.getItem(key) || "";
  } catch {
    return "";
  }
}

function storeDraft(accountId: string, categoryId: string) {
  try {
    localStorage.setItem(LAST_ACCOUNT, accountId);
    localStorage.setItem(LAST_CATEGORY, categoryId);
  } catch {
    // Depolama yoksa form yine kaydeder.
  }
}

function pickId(preferred: string, stored: string, ids: number[]): string {
  if (preferred && ids.indexOf(Number(preferred)) >= 0) {
    return preferred;
  }
  if (stored && ids.indexOf(Number(stored)) >= 0) {
    return stored;
  }
  return "";
}

export function PaymentForm({
  accounts,
  categories,
  editing,
  preferredAccountId,
  onSaved,
  onCancel,
}: PaymentFormProps) {
  const [form, setForm] = useState<PaymentFormState>({
    accountId: "",
    categoryId: "",
    amount: "",
    occurredOn: todayIso(),
    description: "",
    payUrl: "",
  });
  const [error, setError] = useState("");
  const [saving, setSaving] = useState(false);
  const [reading, setReading] = useState(false);
  const [receiptText, setReceiptText] = useState("");

  useEffect(() => {
    if (editing) {
      setForm({
        accountId: String(editing.accountId),
        categoryId: String(editing.categoryId),
        amount: editing.amount,
        occurredOn: editing.occurredOn,
        description: editing.description || "",
        payUrl: editing.payUrl || "",
      });
      setError("");
      setReceiptText("");
      return;
    }
    const accountIds = accounts.map((item) => item.id);
    const categoryIds = categories.map((item) => item.id);
    setForm({
      accountId: pickId(preferredAccountId, readStored(LAST_ACCOUNT), accountIds),
      categoryId: pickId("", readStored(LAST_CATEGORY), categoryIds),
      amount: "",
      occurredOn: todayIso(),
      description: "",
      payUrl: "",
    });
    setError("");
    setReceiptText("");
  }, [editing, accounts, categories, preferredAccountId]);

  function change(event: ChangeEvent<HTMLInputElement | HTMLSelectElement>) {
    const { name, value } = event.target;
    setForm((current) => ({ ...current, [name]: value }));
  }

  async function readReceipt(event: ChangeEvent<HTMLInputElement>) {
    const file = event.target.files && event.target.files[0];
    event.target.value = "";
    if (!file) {
      return;
    }
    const body = new FormData();
    body.append("file", file);
    setReading(true);
    setError("");
    try {
      const response = await apiForm<ReceiptRead>("/api/payments/receipt", body);
      const read = response.data;
      setReceiptText(read.text || "");
      setForm((current) => ({
        ...current,
        amount: read.amount || current.amount,
        occurredOn: read.occurredOn || current.occurredOn,
        description: read.merchant || current.description,
      }));
      if (!read.amount || !read.occurredOn) {
        setError("Fişten tutar veya tarih çıkmadı. Okunan metne bakıp kendin yaz.");
      }
    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setReading(false);
    }
  }

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const category = categories.find((item) => String(item.id) === form.categoryId);
    const amount = normalizeAmount(form.amount);
    if (!form.accountId || !category || !amount || !form.occurredOn) {
      setError("Hesap, kategori, tutar ve tarih gerekli. Tutar 0,01 veya üzeri; 10.300,50 yazabilirsin.");
      return;
    }
    const payload: PaymentWrite = {
      accountId: Number(form.accountId),
      categoryId: category.id,
      amount,
      direction: category.kind,
      occurredOn: form.occurredOn,
      description: blankToNull(form.description),
      payUrl: blankToNull(form.payUrl),
    };
    setSaving(true);
    setError("");
    const path = editing ? "/api/payments/" + editing.id : "/api/payments";
    const method = editing ? "PUT" : "POST";
    try {
      await api<Payment>(path, { method, body: JSON.stringify(payload) });
      storeDraft(form.accountId, form.categoryId);
      onSaved();
    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setSaving(false);
    }
  }

  if (accounts.length === 0 || categories.length === 0) {
    return <p className="muted">Ödeme eklemek için önce bir hesap ve bir kategori oluştur.</p>;
  }

  const selected = categories.find((item) => String(item.id) === form.categoryId);

  return (
    <form className="card form" onSubmit={submit}>
      <h2>{editing ? "Ödemeyi düzelt" : "Yeni ödeme"}</h2>
      <div className="fields">
        <div className="field">
          <label htmlFor="pay-amount">Tutar (TRY)</label>
          <input
            id="pay-amount"
            name="amount"
            inputMode="decimal"
            value={form.amount}
            onChange={change}
            autoFocus
            required
          />
        </div>
        <div className="field">
          <label htmlFor="pay-account">Hesap</label>
          <select id="pay-account" name="accountId" value={form.accountId} onChange={change} required>
            <option value="">Seç</option>
            {accounts.map((account) => (
              <option key={account.id} value={account.id}>
                {account.name}
              </option>
            ))}
          </select>
        </div>
        <div className="field">
          <label htmlFor="pay-category">Kategori</label>
          <select id="pay-category" name="categoryId" value={form.categoryId} onChange={change} required>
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
          <label htmlFor="pay-date">Tarih</label>
          <input id="pay-date" name="occurredOn" type="date" value={form.occurredOn} onChange={change} required />
        </div>
        <div className="field">
          <label htmlFor="pay-description">Açıklama</label>
          <input id="pay-description" name="description" maxLength={255} value={form.description} onChange={change} />
        </div>
        <div className="field span-2">
          <label htmlFor="pay-receipt">Fiş fotoğrafı</label>
          <input
            id="pay-receipt"
            type="file"
            accept="image/jpeg,image/png"
            onChange={readReceipt}
            disabled={reading}
          />
          <p className="muted">Market veya benzin fişi. Tutar ve tarihi kaydetmeden kontrol et.</p>
          {reading ? <p className="muted">Fiş okunuyor…</p> : null}
          {receiptText ? <pre className="receipt-text">{receiptText}</pre> : null}
        </div>
        <div className="field span-2">
          <label htmlFor="pay-url">Ödeme linki</label>
          <input id="pay-url" name="payUrl" type="url" value={form.payUrl} onChange={change} placeholder="https://" />
        </div>
      </div>
      {error ? (
        <p className="error" role="alert">
          {error}
        </p>
      ) : null}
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
