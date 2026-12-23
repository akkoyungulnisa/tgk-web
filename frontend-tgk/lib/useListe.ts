"use client";

import { useCallback, useEffect, useState } from "react";
import { api, ApiHatasi, hataMetni } from "./api";

// Bir API listesini yükler. `surum` değiştiğinde (ör. yeni kayıt eklendiğinde) liste yeniden çekilir.
export function useListe<T>(url: string, surum = 0) {
  const [liste, setListe] = useState<T[] | null>(null);
  const [hata, setHata] = useState<string | null>(null);
  const [yerelSurum, setYerelSurum] = useState(0);

  useEffect(() => {
    let iptal = false;
    api<T[]>(url)
      .then((veri) => {
        if (!Array.isArray(veri)) throw new ApiHatasi("Sunucudan beklenmeyen yanıt geldi.");
        if (!iptal) {
          setListe(veri);
          setHata(null);
        }
      })
      .catch((e) => {
        if (!iptal) setHata(hataMetni(e));
      });
    return () => {
      iptal = true;
    };
  }, [url, surum, yerelSurum]);

  const yenile = useCallback(() => setYerelSurum((s) => s + 1), []);

  return { liste, hata, yenile };
}
