import { useState, type FormEvent } from "react";
import { api, errorMessage, saveToken } from "../api";
import type { AuthToken, LoginRequest } from "../types";

type LoginPageProps = {
  onLoggedIn: (token: string) => void;
};

export function LoginPage({ onLoggedIn }: LoginPageProps) {
  const [mode, setMode] = useState<"login" | "register">("login");
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [error, setError] = useState("");
  const [saving, setSaving] = useState(false);

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setError("");
    setSaving(true);
    const path = mode === "login" ? "/api/auth/login" : "/api/auth/register";
    const payload: LoginRequest = { email: email.trim(), password };
    try {
      const body = await api<AuthToken>(path, {
        method: "POST",
        body: JSON.stringify(payload),
      });
      saveToken(body.data.accessToken);
      onLoggedIn(body.data.accessToken);
    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setSaving(false);
    }
  }

  const title = mode === "login" ? "Giriş" : "Kayıt";
  const prompt = mode === "login" ? "Hesabın yok mu?" : "Zaten hesabın var mı?";
  const switchLabel = mode === "login" ? "Kayıt ol" : "Giriş yap";

  return (
    <div className="login-screen">
      <section className="login-hero">
        <p className="brand">
          Finance <span>Tracker</span>
        </p>
        <h1>Gelir ve gider tek yerde.</h1>
        <ul className="login-points">
          <li>Hesaba dokun, bu ay nereye gittiğini gör.</li>
          <li>Aylık özet, yeşil gelir, kırmızı gider.</li>
        </ul>
      </section>
      <form className="card form login-card" onSubmit={submit}>
        <h1>{title}</h1>
        <div className="field">
          <label htmlFor="email">E-posta</label>
          <input
            id="email"
            type="email"
            autoComplete="username"
            value={email}
            onChange={(event) => setEmail(event.target.value)}
            required
          />
        </div>
        <div className="field">
          <label htmlFor="password">Şifre</label>
          <input
            id="password"
            type="password"
            autoComplete={mode === "login" ? "current-password" : "new-password"}
            minLength={mode === "register" ? 8 : undefined}
            value={password}
            onChange={(event) => setPassword(event.target.value)}
            required
          />
        </div>
        {mode === "register" ? (
          <p className="muted">Şifre en az 8 karakter. Kayıt yalnız aile listesindeki e-posta ile açılır.</p>
        ) : null}
        {error ? (
          <p className="error" role="alert">
            {error}
          </p>
        ) : null}
        <button type="submit" disabled={saving}>
          {saving ? "Bekleniyor…" : title}
        </button>
        <div className="switch-mode">
          <p className="muted">{prompt}</p>
          <button
            type="button"
            className="text-button"
            onClick={() => {
              setMode(mode === "login" ? "register" : "login");
              setError("");
            }}
          >
            {switchLabel}
          </button>
        </div>
      </form>
    </div>
  );
}
