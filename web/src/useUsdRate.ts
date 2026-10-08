import { useEffect, useState } from "react";
import { api } from "./api";
import type { UsdRate } from "./types";

export function useUsdRate() {
  const [rate, setRate] = useState<UsdRate | null>(null);
  const [error, setError] = useState("");

  useEffect(() => {
    let active = true;
    api<UsdRate>("/api/exchange-rates/usd")
      .then((body) => {
        if (active) {
          setRate(body.data);
        }
      })
      .catch(() => {
        if (active) {
          setError("Dolar kuru alınamadı. Tutarlar TL olarak duruyor.");
        }
      });
    return () => {
      active = false;
    };
  }, []);

  return { rate, error };
}
