"use client";

import { createContext, useCallback, useContext, useRef, useState } from "react";

type BildirimTuru = "basari" | "hata";
interface Bildirim {
  id: number;
  mesaj: string;
  tur: BildirimTuru;
}

const BildirimContext = createContext<(mesaj: string, tur?: BildirimTuru) => void>(() => {});

export function useBildir() {
  return useContext(BildirimContext);
}

export function BildirimSaglayici({ children }: { children: React.ReactNode }) {
  const [liste, setListe] = useState<Bildirim[]>([]);
  const sayac = useRef(0);

  const kaldir = useCallback((id: number) => {
    setListe((l) => l.filter((b) => b.id !== id));
  }, []);

  const bildir = useCallback(
    (mesaj: string, tur: BildirimTuru = "basari") => {
      const id = ++sayac.current;
      setListe((l) => [...l, { id, mesaj, tur }]);
      setTimeout(() => kaldir(id), tur === "hata" ? 8000 : 4000);
    },
    [kaldir],
  );

  return (
    <BildirimContext.Provider value={bildir}>
      {children}
      {liste.length > 0 && (
        <div className="bildirimler">
          {liste.map((b) => (
            <div
              key={b.id}
              className={`bildirim bildirim-${b.tur}`}
              role={b.tur === "hata" ? "alert" : "status"}
              title="Kapatmak için tıklayın"
              onClick={() => kaldir(b.id)}
            >
              {b.mesaj}
            </div>
          ))}
        </div>
      )}
    </BildirimContext.Provider>
  );
}
