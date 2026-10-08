import { useEffect, useState, type ChangeEvent, type FormEvent } from "react";
import { api, errorMessage } from "../api";
import { blankToNull, kindLabel } from "../format";
import type { Category, CategoryKind, CategoryWrite } from "../types";

type CategoryFormState = {
  name: string;
  kind: CategoryKind;
  payUrl: string;
};

const emptyForm: CategoryFormState = { name: "", kind: "EXPENSE", payUrl: "" };

export function CategoriesPage() {
  const [categories, setCategories] = useState<Category[]>([]);
  const [form, setForm] = useState<CategoryFormState>(emptyForm);
  const [editingId, setEditingId] = useState<number | null>(null);
  const [writing, setWriting] = useState(false);
  const [error, setError] = useState("");
  const [saving, setSaving] = useState(false);
  const [loading, setLoading] = useState(true);
  const formOpen = writing || editingId !== null;

  function load() {
    return api<Category[]>("/api/categories")
      .then((body) => setCategories(body.data || []))
      .catch((err: unknown) => setError(errorMessage(err)))
      .finally(() => setLoading(false));
  }

  useEffect(() => {
    load();
  }, []);

  function startEdit(category: Category) {
    setWriting(false);
    setEditingId(category.id);
    setForm({
      name: category.name,
      kind: category.kind,
      payUrl: category.payUrl || "",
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
    const payload: CategoryWrite = {
      name: form.name.trim(),
      kind: form.kind,
      payUrl: blankToNull(form.payUrl),
    };
    const path = editingId ? "/api/categories/" + editingId : "/api/categories";
    const method = editingId ? "PUT" : "POST";
    try {
      await api<Category>(path, { method, body: JSON.stringify(payload) });
      closeForm();
      await load();
    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setSaving(false);
    }
  }

  async function remove(category: Category) {
    if (!window.confirm("Bu kategori silinsin mi?")) {
      return;
    }
    setError("");
    try {
      await api<string>("/api/categories/" + category.id, { method: "DELETE" });
      if (editingId === category.id) {
        closeForm();
      }
      await load();
    } catch (err) {
      setError(errorMessage(err));
    }
  }

  function changeKind(event: ChangeEvent<HTMLSelectElement>) {
    const kind: CategoryKind = event.target.value === "INCOME" ? "INCOME" : "EXPENSE";
    setForm((current) => ({ ...current, kind }));
  }

  return (
    <section>
      <div className="track-head">
        <h1>Kategoriler</h1>
        {!formOpen ? (
          <button type="button" onClick={() => setWriting(true)}>
            Kategori ekle
          </button>
        ) : null}
      </div>
      {error ? <p className="error" role="alert">{error}</p> : null}
      {formOpen ? (
        <form className="card form" onSubmit={submit}>
          <h2>{editingId ? "Kategoriyi düzelt" : "Yeni kategori"}</h2>
          <div className="fields">
            <div className="field">
              <label htmlFor="category-name">Ad</label>
              <input
                id="category-name"
                name="name"
                maxLength={80}
                value={form.name}
                onChange={(event) => setForm((current) => ({ ...current, name: event.target.value }))}
                required
              />
            </div>
            <div className="field">
              <label htmlFor="category-kind">Tür</label>
              <select id="category-kind" name="kind" value={form.kind} onChange={changeKind}>
                <option value="EXPENSE">Gider</option>
                <option value="INCOME">Gelir</option>
              </select>
            </div>
            <div className="field span-2">
              <label htmlFor="category-url">Ödeme linki</label>
              <input
                id="category-url"
                name="payUrl"
                type="url"
                value={form.payUrl}
                onChange={(event) => setForm((current) => ({ ...current, payUrl: event.target.value }))}
                placeholder="https://"
              />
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
      {!loading && !error && categories.length === 0 ? (
        <p className="muted">Kategori yok. Kategori ekle ile aç.</p>
      ) : null}
      <ul className="list">
        {categories.map((category) => (
          <li
            key={category.id}
            className={category.kind === "INCOME" ? "card item income-card" : "card item expense-card"}
          >
            <div>
              <p className="item-title">
                {category.name}
                <span className={category.kind === "INCOME" ? "tag income" : "tag expense"}>
                  {kindLabel(category.kind)}
                </span>
              </p>
              {category.payUrl ? (
                <a href={category.payUrl} target="_blank" rel="noreferrer">
                  Ödeme sayfası
                </a>
              ) : null}
            </div>
            <div className="actions">
              <button type="button" className="secondary" onClick={() => startEdit(category)}>
                Düzelt
              </button>
              <button type="button" className="danger" onClick={() => remove(category)}>
                Sil
              </button>
            </div>
          </li>
        ))}
      </ul>
    </section>
  );
}
