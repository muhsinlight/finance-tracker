import { useEffect, useState } from "react";
import type { PageId } from "../types";

const daily: { id: PageId; label: string }[] = [
  { id: "payments", label: "Takip" },
  { id: "summary", label: "Özet" },
];

const setup: { id: PageId; label: string }[] = [
  { id: "accounts", label: "Hesaplar" },
  { id: "categories", label: "Kategoriler" },
  { id: "recurring", label: "Tekrarlayan" },
];

const setupIds: PageId[] = ["accounts", "categories", "recurring"];

type NavProps = {
  page: PageId;
  onPage: (page: PageId) => void;
  onLogout: () => void;
};

export function Nav({ page, onPage, onLogout }: NavProps) {
  const onSetup = setupIds.indexOf(page) >= 0;
  const [setupOpen, setSetupOpen] = useState(onSetup);

  useEffect(() => {
    if (onSetup) {
      setSetupOpen(true);
    }
  }, [onSetup]);

  return (
    <header className="nav">
      <p className="brand">
        Finance <span>Tracker</span>
      </p>
      <nav className="nav-links">
        {daily.map((item) => (
          <button
            key={item.id}
            type="button"
            className={page === item.id ? "nav-link active" : "nav-link"}
            onClick={() => onPage(item.id)}
          >
            {item.label}
          </button>
        ))}
      </nav>
      <div className={setupOpen ? "nav-setup open" : "nav-setup"}>
        <p className="nav-group">Ayarlar</p>
        <button
          type="button"
          className={onSetup ? "nav-link nav-setup-toggle active" : "nav-link nav-setup-toggle"}
          onClick={() => setSetupOpen(!setupOpen)}
          aria-expanded={setupOpen}
        >
          Ayarlar
        </button>
        <div className="nav-setup-links">
          {setup.map((item) => (
            <button
              key={item.id}
              type="button"
              className={page === item.id ? "nav-link active" : "nav-link"}
              onClick={() => onPage(item.id)}
            >
              {item.label}
            </button>
          ))}
        </div>
      </div>
      <div className="nav-account">
        <button
          type="button"
          className={page === "password" ? "nav-link active" : "nav-link"}
          onClick={() => onPage("password")}
        >
          Şifreyi değiştir
        </button>
        <button type="button" className="nav-link logout" onClick={onLogout}>
          Çıkış
        </button>
      </div>
    </header>
  );
}
