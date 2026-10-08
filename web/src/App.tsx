import { useEffect, useState, type ReactElement } from "react";
import { getToken, logout } from "./api";
import { Nav } from "./components/Nav";
import { AccountsPage } from "./pages/AccountsPage";
import { CategoriesPage } from "./pages/CategoriesPage";
import { LoginPage } from "./pages/LoginPage";
import { PasswordPage } from "./pages/PasswordPage";
import { PaymentsPage } from "./pages/PaymentsPage";
import { RecurringPage } from "./pages/RecurringPage";
import { SummaryPage } from "./pages/SummaryPage";
import type { PageId } from "./types";

const pages: Record<PageId, () => ReactElement> = {
  payments: PaymentsPage,
  summary: SummaryPage,
  accounts: AccountsPage,
  categories: CategoriesPage,
  recurring: RecurringPage,
  password: PasswordPage,
};

export function App() {
  const [token, setToken] = useState(getToken);
  const [page, setPage] = useState<PageId>("payments");

  useEffect(() => {
    function onLost() {
      setToken(null);
    }
    window.addEventListener("auth-lost", onLost);
    return () => window.removeEventListener("auth-lost", onLost);
  }, []);

  if (!token) {
    return <LoginPage onLoggedIn={setToken} />;
  }

  const Page = pages[page];

  async function handleLogout() {
    await logout();
    setToken(null);
    setPage("payments");
  }

  return (
    <div className="shell">
      <Nav page={page} onPage={setPage} onLogout={handleLogout} />
      <main className="main">
        <Page />
      </main>
    </div>
  );
}
