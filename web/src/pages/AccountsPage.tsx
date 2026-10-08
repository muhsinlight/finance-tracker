import { useEffect, useState, type ChangeEvent, type FormEvent } from "react";
import { api, errorMessage } from "../api";
import { formatMoney, normalizeOpeningAmount, typeLabel } from "../format";
import type { Account, AccountType, AccountWrite } from "../types";

type AccountFormState = {
  name: string;
  type: AccountType;
  openingBalance: string;
};

const emptyForm: AccountFormState = { name: "", type: "CASH", openingBalance: "" };

export function AccountsPage() {
  const [accounts, setAccounts] = useState<Account[]>([]);
  const [form, setForm] = useState<AccountFormState>(emptyForm);
  const [editingId, setEditingId] = useState<number | null>(null);
  const [writing, setWriting] = useState(false);
  const [error, setError] = useState("");
  const [saving, setSaving] = useState(false);
  const [loading, setLoading] = useState(true);
  const formOpen = writing || editingId !== null;

  function load() {
    return api<Account[]>("/api/accounts")
      .then((body) => setAccounts(body.data || []))
      .catch((err: unknown) => setError(errorMessage(err)))
      .finally(() => setLoading(false));
  }

  useEffect(() => {
    load();
  }, []);

  function startEdit(account: Account) {
    setWriting(false);
    setEditingId(account.id);
    setForm({
      name: account.name,
      type: account.type,
      openingBalance: account.openingBalance === "0.00" || account.openingBalance === "0" ? "" : account.openingBalance,
    });
    setError("");
  }

  function closeForm() {
    setWriting(false);
    setEditingId(null);
    setForm(emptyForm);
  }

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setSaving(true);
    setError("");
    const openingBalance = normalizeOpeningAmount(form.openingBalance);
    if (!openingBalance) {
      setError("Bakiye 0 veya üzeri olmalı. 10.300 veya 10.300,50 yazabilirsin.");
      setSaving(false);
      return;
    }
    const payload: AccountWrite = { name: form.name.trim(), type: form.type, openingBalance };
    const path = editingId ? "/api/accounts/" + editingId : "/api/accounts";
    const method = editingId ? "PUT" : "POST";
    try {
      await api<Account>(path, { method, body: JSON.stringify(payload) });
      closeForm();
      await load();
    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setSaving(false);
    }
  }

  async function remove(account: Account) {
    if (!window.confirm("Bu hesap silinsin mi?")) {
      return;
    }
    setError("");
    try {
      await api<string>("/api/accounts/" + account.id, { method: "DELETE" });
      if (editingId === account.id) {
        closeForm();
      }
      await load();
    } catch (err) {
      setError(errorMessage(err));
    }
  }

  function changeType(event: ChangeEvent<HTMLSelectElement>) {
    const type: AccountType = event.target.value === "BANK" ? "BANK" : "CASH";
    setForm((current) => ({ ...current, type }));
  }

  return (
    <section>
      <div className="track-head">
        <h1>Hesaplar</h1>
        {!formOpen ? (
          <button type="button" onClick={() => setWriting(true)}>
            Hesap ekle
          </button>
        ) : null}
      </div>
      {error ? <p className="error" role="alert">{error}</p> : null}
      {formOpen ? (
        <form className="card form" onSubmit={submit}>
          <h2>{editingId ? "Hesabı düzelt" : "Yeni hesap"}</h2>
          <div className="fields">
            <div className="field">
              <label htmlFor="account-name">Ad</label>
              <input
                id="account-name"
                name="name"
                maxLength={80}
                value={form.name}
                onChange={(event) => setForm((current) => ({ ...current, name: event.target.value }))}
                required
              />
            </div>
            <div className="field">
              <label htmlFor="account-type">Tip</label>
              <select id="account-type" name="type" value={form.type} onChange={changeType}>
                <option value="CASH">Nakit</option>
                <option value="BANK">Banka</option>
              </select>
            </div>
            <div className="field span-2">
              <label htmlFor="account-opening">Başlangıç bakiyesi (TRY)</label>
              <input
                id="account-opening"
                name="openingBalance"
                inputMode="decimal"
                placeholder="10.300,00"
                value={form.openingBalance}
                onChange={(event) => setForm((current) => ({ ...current, openingBalance: event.target.value }))}
              />
              <p className="muted">Hesapta duran para. Ödemeler buna eklenir.</p>
            </div>
          </div>
          <div className="actions">
            <button type="submit" disabled={saving}>
              {saving ? "Kaydediliyor…" : editingId ? "Güncelle" : "Ekle"}
            </button>
            <button type="button" className="secondary" onClick={closeForm}>
              Vazgeç
            </button>
          </div>
        </form>
      ) : null}
      {loading ? <p className="muted">Yükleniyor…</p> : null}
      {!loading && !error && accounts.length === 0 ? <p className="muted">Hesap yok. Hesap ekle ile aç.</p> : null}
      <ul className="list">
        {accounts.map((account) => (
          <li key={account.id} className={account.type === "CASH" ? "card item cash-card" : "card item bank-card"}>
            <div>
              <p className="item-title">{account.name}</p>
              <p className="muted">
                {typeLabel(account.type)} · {account.currency}
              </p>
            </div>
            <div>
              <p className="money">{formatMoney(account.balance)}</p>
            </div>
            <div className="actions">
              <button type="button" className="secondary" onClick={() => startEdit(account)}>
                Düzelt
              </button>
              <button type="button" className="danger" onClick={() => remove(account)}>
                Sil
              </button>
            </div>
          </li>
        ))}
      </ul>
    </section>
  );
}
