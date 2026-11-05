import { useState, type FormEvent } from "react";
import { api, errorMessage, saveToken } from "../api";
import type { AuthToken, ChangePasswordRequest } from "../types";

export function PasswordPage() {
  const [code, setCode] = useState("");
  const [newPassword, setNewPassword] = useState("");
  const [message, setMessage] = useState("");
  const [error, setError] = useState("");
  const [saving, setSaving] = useState(false);

  async function sendCode() {
    setError("");
    setMessage("");
    setSaving(true);
    try {
      const body = await api<string>("/api/auth/password/code", { method: "POST" });
      setMessage(body.message || "Kod gönderildi");
    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setSaving(false);
    }
  }

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setError("");
    setMessage("");
    setSaving(true);
    const payload: ChangePasswordRequest = { code: code.trim(), newPassword };
    try {
      const body = await api<AuthToken>("/api/auth/password", {
        method: "POST",
        body: JSON.stringify(payload),
      });
      saveToken(body.data.accessToken);
      setMessage(body.message || "Şifre değişti");
      setCode("");
      setNewPassword("");
    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setSaving(false);
    }
  }

  return (
    <section>
      <h1>Şifreyi değiştir</h1>
      <p className="muted">Kod, giriş yaptığın e-postaya gider. Mail kapalıysa kod gönderilmez.</p>
      <form className="card form" onSubmit={submit}>
        <button type="button" className="secondary" onClick={sendCode} disabled={saving}>
          Kod gönder
        </button>
        <div className="field">
          <label htmlFor="password-code">6 haneli kod</label>
          <input
            id="password-code"
            inputMode="numeric"
            pattern="\d{6}"
            maxLength={6}
            value={code}
            onChange={(event) => setCode(event.target.value)}
            required
          />
        </div>
        <div className="field">
          <label htmlFor="new-password">Yeni şifre</label>
          <input
            id="new-password"
            type="password"
            minLength={8}
            autoComplete="new-password"
            value={newPassword}
            onChange={(event) => setNewPassword(event.target.value)}
            required
          />
        </div>
        {message ? <p className="ok">{message}</p> : null}
        {error ? <p className="error" role="alert">{error}</p> : null}
        <button type="submit" disabled={saving}>
          Şifreyi değiştir
        </button>
      </form>
    </section>
  );
}
